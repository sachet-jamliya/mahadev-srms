package com.mahadev.srms.vehicle.service;

import com.mahadev.srms.common.storage.StoredFileNames;
import com.mahadev.srms.customer.entity.CustomerDocument;
import com.mahadev.srms.customer.repository.CustomerDocumentRepository;
import com.mahadev.srms.customer.service.DocumentStorageService;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.vehicle.repository.CustomerVehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * One-time, on startup: gives files uploaded before meaningful names existed (random UUID names in the storage root)
 * their meaningful name inside the customer's folder, e.g. CUST-0001/CUST-0001_Kavita-Patel_Aadhaar-Front_20261201-163045.png,
 * using the original upload time. Also moves insurance copies from the old 60-character insurance_copy_stored_name column
 * to insurance_copy_path. Safe to run every start: files already renamed are skipped. Each file is moved and recorded on
 * its own; if the database update fails, the file is moved back.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoredFileNameMigration implements ApplicationRunner {

    private static final String LEGACY_INSURANCE_COLUMN = "insurance_copy_stored_name";

    private final CustomerDocumentRepository documentRepository;
    private final CustomerVehicleRepository vehicleRepository;
    private final DocumentStorageService storage;
    private final PlatformTransactionManager transactionManager;
    private final DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) {
        int documents = renameDocuments();
        int insuranceCopies = renameLegacyInsuranceCopies();
        if (documents + insuranceCopies > 0) {
            log.info("Renamed {} document(s) and {} insurance cop(ies) to meaningful file names", documents, insuranceCopies);
        } else {
            log.debug("Stored file name migration: nothing to rename");
        }
    }

    private int renameDocuments() {
        int renamed = 0;
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        for (CustomerDocument document : documentRepository.findStoredWithoutFolder()) {
            String oldName = document.getStoredFileName();
            if (!storage.exists(oldName)) {
                log.warn("Document {} points to missing file {}; left as is", document.getId(), oldName);
                continue;
            }
            Instant uploaded = document.getCreatedAt() == null ? Instant.now() : document.getCreatedAt();
            String newName = storage.move(oldName, StoredFileNames.customerFile(document.getCustomer().getCustomerCode(),
                    document.getCustomer().getFullName(), document.getDocumentType().fileLabel(), uploaded));
            try {
                tx.executeWithoutResult(status -> {
                    CustomerDocument fresh = documentRepository.findById(document.getId()).orElseThrow();
                    fresh.setStoredFileName(newName);
                });
                renamed++;
            } catch (RuntimeException e) {
                moveBack(newName, oldName, e);
            }
        }
        return renamed;
    }

    private int renameLegacyInsuranceCopies() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        if (!hasColumn(LEGACY_INSURANCE_COLUMN)) {
            return 0;
        }
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select id, " + LEGACY_INSURANCE_COLUMN + " as old_name from customer_vehicles"
                        + " where " + LEGACY_INSURANCE_COLUMN + " is not null and insurance_copy_path is null");
        int renamed = 0;
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        for (Map<String, Object> row : rows) {
            long vehicleId = ((Number) row.get("id")).longValue();
            String oldName = (String) row.get("old_name");
            if (!storage.exists(oldName)) {
                log.warn("Vehicle {} insurance copy points to missing file {}; left as is", vehicleId, oldName);
                continue;
            }
            // Read the scooter and its customer inside a session to build the name.
            String baseName = tx.execute(status -> {
                CustomerVehicle vehicle = vehicleRepository.findById(vehicleId).orElseThrow();
                Instant uploaded = vehicle.getInsuranceCopyUploadedAt() == null ? Instant.now() : vehicle.getInsuranceCopyUploadedAt();
                return VehicleInsuranceCopyService.insuranceFileName(vehicle, uploaded);
            });
            String newName = storage.move(oldName, baseName);
            try {
                tx.executeWithoutResult(status -> {
                    CustomerVehicle fresh = vehicleRepository.findById(vehicleId).orElseThrow();
                    fresh.setInsuranceCopyStoredName(newName);
                    vehicleRepository.flush();
                    jdbc.update("update customer_vehicles set " + LEGACY_INSURANCE_COLUMN + " = null where id = ?", vehicleId);
                });
                renamed++;
            } catch (RuntimeException e) {
                moveBack(newName, oldName, e);
            }
        }
        return renamed;
    }

    private void moveBack(String newName, String oldName, RuntimeException cause) {
        log.error("Could not record new name {}; moving the file back to {}", newName, oldName, cause);
        String oldBase = oldName.substring(0, oldName.length() - StoredFileNames.extensionOf(oldName).length());
        storage.move(newName, oldBase);
    }

    /** Whether customer_vehicles still has the given column (databases created before the rename). */
    private boolean hasColumn(String column) {
        try (Connection connection = dataSource.getConnection()) {
            for (String table : new String[]{"customer_vehicles", "CUSTOMER_VEHICLES"}) {
                for (String name : new String[]{column, column.toUpperCase()}) {
                    try (ResultSet rs = connection.getMetaData().getColumns(connection.getCatalog(), null, table, name)) {
                        if (rs.next()) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (SQLException e) {
            log.warn("Could not inspect customer_vehicles columns; skipping insurance copy rename", e);
            return false;
        }
    }
}
