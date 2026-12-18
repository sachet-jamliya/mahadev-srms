package com.mahadev.srms.vehicle.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.storage.StoredFileNames;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.service.CustomerActivityService;
import com.mahadev.srms.customer.service.DocumentStorageService;
import com.mahadev.srms.vehicle.dto.InsuranceCopyLink;
import com.mahadev.srms.vehicle.dto.VehicleResponse;
import com.mahadev.srms.vehicle.entity.CustomerVehicle;
import com.mahadev.srms.vehicle.repository.CustomerVehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Locale;

/** The customer's insurance policy copy (PDF only) attached to their scooter: one file per scooter. */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleInsuranceCopyService {

    private static final byte[] PDF_MAGIC = "%PDF".getBytes(StandardCharsets.US_ASCII);

    private final CustomerVehicleRepository vehicleRepository;
    private final DocumentStorageService storage;
    private final CustomerActivityService activityService;

    public record InsuranceCopyFile(Resource resource, String fileName) {
    }

    /** Uploads the PDF, replacing any earlier copy (the old file is removed once the change is saved). */
    @Transactional
    public VehicleResponse upload(Long customerId, Long vehicleId, MultipartFile file) {
        CustomerVehicle vehicle = find(customerId, vehicleId);
        requirePdf(file);
        String storedName = storage.store(file, insuranceFileName(vehicle, Instant.now()));
        String previous = vehicle.getInsuranceCopyStoredName();
        cleanUpAfterCompletion(storedName, previous);

        vehicle.setInsuranceCopyStoredName(storedName);
        vehicle.setInsuranceCopyFileName(fileName(file));
        vehicle.setInsuranceCopyFileSize(file.getSize());
        vehicle.setInsuranceCopyUploadedAt(Instant.now());
        activityService.record(vehicle.getCustomer(), ActivityType.DOCUMENT_UPLOADED,
                "Insurance copy " + (previous == null ? "uploaded" : "replaced") + " for " + vehicle.getModelName()
                        + " (" + vehicle.getChassisNumber() + ")", "VEHICLE", vehicleId);
        log.info("Insurance copy {} for vehicle {} (chassis {}) of customer {}, {} bytes",
                previous == null ? "uploaded" : "replaced", vehicleId, vehicle.getChassisNumber(), customerId, file.getSize());
        return VehicleMapper.toResponse(vehicle);
    }

    /** Insurance copies of several customers in one call (newest purchase first), keyed by customer id. */
    @Transactional(readOnly = true)
    public Map<Long, List<InsuranceCopyLink>> byCustomers(Collection<Long> customerIds) {
        log.debug("Loading insurance copies of {} customer(s)", customerIds.size());
        if (customerIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<InsuranceCopyLink>> copies = vehicleRepository
                .findByCustomerIdInAndInsuranceCopyStoredNameIsNotNullOrderByPurchaseDateDescIdDesc(customerIds)
                .stream()
                .collect(Collectors.groupingBy(v -> v.getCustomer().getId(), LinkedHashMap::new,
                        Collectors.mapping(v -> new InsuranceCopyLink(v.getId(), v.getModelName(), v.getChassisNumber(),
                                StoredFileNames.fileNameOf(v.getInsuranceCopyStoredName()),
                                "/api/customers/%d/vehicles/%d/insurance-copy".formatted(v.getCustomer().getId(), v.getId())),
                                Collectors.toList())));
        log.debug("{} of {} customer(s) have insurance copies", copies.size(), customerIds.size());
        return copies;
    }

    @Transactional(readOnly = true)
    public InsuranceCopyFile download(Long customerId, Long vehicleId) {
        log.debug("Loading insurance copy of vehicle {} (customer {})", vehicleId, customerId);
        CustomerVehicle vehicle = find(customerId, vehicleId);
        if (vehicle.getInsuranceCopyStoredName() == null) {
            throw new ResourceNotFoundException("Insurance copy for vehicle", vehicleId);
        }
        return new InsuranceCopyFile(storage.load(vehicle.getInsuranceCopyStoredName()),
                StoredFileNames.fileNameOf(vehicle.getInsuranceCopyStoredName()));
    }

    @Transactional
    public void delete(Long customerId, Long vehicleId) {
        CustomerVehicle vehicle = find(customerId, vehicleId);
        String storedName = vehicle.getInsuranceCopyStoredName();
        if (storedName == null) {
            log.debug("Vehicle {} has no insurance copy; nothing to delete", vehicleId);
            return;
        }
        vehicle.setInsuranceCopyStoredName(null);
        vehicle.setInsuranceCopyFileName(null);
        vehicle.setInsuranceCopyFileSize(null);
        vehicle.setInsuranceCopyUploadedAt(null);
        deleteAfterCommit(storage, storedName);
        activityService.record(vehicle.getCustomer(), ActivityType.DOCUMENT_DELETED,
                "Insurance copy removed for " + vehicle.getModelName() + " (" + vehicle.getChassisNumber() + ")",
                "VEHICLE", vehicleId);
        log.info("Insurance copy deleted for vehicle {} (chassis {}) of customer {}", vehicleId,
                vehicle.getChassisNumber(), customerId);
    }

    /** e.g. CUST-0001/CUST-0001_Kavita-Patel_Insurance_MP09AB4321_20261201-163110 (chassis if not registered yet). */
    static String insuranceFileName(CustomerVehicle v, Instant at) {
        String reference = v.getRegistrationNumber() != null ? v.getRegistrationNumber() : v.getChassisNumber();
        return StoredFileNames.customerFile(v.getCustomer().getCustomerCode(), v.getCustomer().getFullName(),
                "Insurance", reference, at);
    }

    /** Removes a stored file only once the surrounding transaction has committed. */
    static void deleteAfterCommit(DocumentStorageService storage, String storedName) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.delete(storedName);
            }
        });
    }

    /** On rollback drop the new file; on commit drop the file it replaced. */
    private void cleanUpAfterCompletion(String newFile, String replacedFile) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    log.debug("Upload not saved (status {}); removing the new insurance copy file", status);
                    storage.delete(newFile);
                } else if (replacedFile != null) {
                    storage.delete(replacedFile);
                }
            }
        });
    }

    /** Checks both the declared type and the file's first bytes, so a renamed image or document is rejected. */
    private static void requirePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Choose a PDF file to upload");
        }
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(PDF_MAGIC.length);
        } catch (IOException e) {
            log.error("Could not read the uploaded insurance copy ({} bytes)", file.getSize(), e);
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
        if (!type.equals("application/pdf") || !Arrays.equals(head, PDF_MAGIC)) {
            throw new BusinessRuleException("The insurance copy must be a PDF file");
        }
    }

    private static String fileName(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "insurance-copy.pdf";
        }
        name = name.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).trim();
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    private CustomerVehicle find(Long customerId, Long vehicleId) {
        return vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId));
    }
}
