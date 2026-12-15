package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.storage.StoredFileNames;
import com.mahadev.srms.customer.dto.DocumentResponse;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerDocument;
import com.mahadev.srms.customer.entity.DocumentType;
import com.mahadev.srms.customer.repository.CustomerDocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerDocumentService {

    private final CustomerService customerService;
    private final CustomerDocumentRepository documentRepository;
    private final DocumentStorageService storage;
    private final CustomerActivityService activityService;

    public record DocumentFile(Resource resource, String contentType, String fileName) {
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> list(Long customerId) {
        log.debug("Listing documents of customer {}", customerId);
        customerService.getEntity(customerId);
        return documentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(CustomerMapper::toResponse).toList();
    }

    @Transactional
    public DocumentResponse upload(Long customerId, DocumentType type, MultipartFile file, String remarks, String uploadedBy) {
        Customer customer = customerService.getEntity(customerId);
        if (type.isKycImage()) {
            requireImage(file);
        }
        String storedName = storage.store(file, StoredFileNames.customerFile(
                customer.getCustomerCode(), customer.getFullName(), type.fileLabel(), Instant.now()));
        // If the database insert fails, remove the file that was just written.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    log.debug("Upload for customer {} not committed, removing the stored file", customerId);
                    storage.delete(storedName);
                }
            }
        });

        CustomerDocument document = new CustomerDocument();
        document.setCustomer(customer);
        document.setDocumentType(type);
        document.setOriginalFileName(safeFileName(file.getOriginalFilename()));
        document.setStoredFileName(storedName);
        // Some browsers send the non-standard "image/jpg"; store the standard type so downloads display correctly.
        document.setContentType("image/jpg".equalsIgnoreCase(file.getContentType()) ? "image/jpeg" : file.getContentType());
        document.setFileSize(file.getSize());
        document.setRemarks(CustomerMapper.clean(remarks));
        document.setUploadedBy(CustomerMapper.clean(uploadedBy));
        if (type.isKycImage()) {
            replaceEarlier(customerId, type);
        }
        document = documentRepository.save(document);

        activityService.record(customer, ActivityType.DOCUMENT_UPLOADED,
                "Document uploaded: " + type.displayName(), "DOCUMENT", document.getId());
        log.info("Document {} ({}) uploaded for customer {} ({}), {} bytes", document.getId(), type,
                customerId, customer.getCustomerCode(), document.getFileSize());
        return CustomerMapper.toResponse(document);
    }

    @Transactional(readOnly = true)
    public DocumentFile download(Long customerId, Long documentId) {
        CustomerDocument document = load(customerId, documentId);
        log.debug("Downloading document {} ({}) of customer {}", documentId, document.getDocumentType(), customerId);
        return new DocumentFile(storage.load(document.getStoredFileName()),
                document.getContentType(), StoredFileNames.fileNameOf(document.getStoredFileName()));
    }

    @Transactional
    public void delete(Long customerId, Long documentId) {
        CustomerDocument document = load(customerId, documentId);
        String storedName = document.getStoredFileName();
        documentRepository.delete(document);
        activityService.record(document.getCustomer(), ActivityType.DOCUMENT_DELETED,
                "Document deleted: " + document.getDocumentType().displayName(), "DOCUMENT", documentId);
        log.info("Document {} ({}) of customer {} deleted", documentId, document.getDocumentType(), customerId);
        // Remove the file only once the database change is committed.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.delete(storedName);
            }
        });
    }

    /** A customer keeps one Aadhaar front, one Aadhaar back and one PAN photo: drop the earlier one on replace. */
    private void replaceEarlier(Long customerId, DocumentType type) {
        for (CustomerDocument earlier : documentRepository.findByCustomerIdAndDocumentType(customerId, type)) {
            String storedName = earlier.getStoredFileName();
            log.debug("Replacing earlier document {} ({}) of customer {}", earlier.getId(), type, customerId);
            documentRepository.delete(earlier);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    storage.delete(storedName);
                }
            });
        }
    }

    /** JPEG or PNG only, checked by content as well as declared type, so a renamed PDF is rejected. */
    private static void requireImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Choose an image file to upload");
        }
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(4);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
        boolean jpeg = head.length >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF;
        boolean png = head.length == 4 && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G';
        boolean declaredImage = type.equals("image/jpeg") || type.equals("image/jpg") || type.equals("image/png");
        if (!declaredImage || !(jpeg || png)) {
            throw new BusinessRuleException("Aadhaar and PAN card photos must be JPEG, JPG or PNG images");
        }
    }

    private CustomerDocument load(Long customerId, Long documentId) {
        return documentRepository.findByIdAndCustomerId(documentId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", documentId));
    }

    private static String safeFileName(String original) {
        String name = StringUtils.getFilename(StringUtils.cleanPath(original == null ? "" : original));
        if (!StringUtils.hasText(name)) {
            return "document";
        }
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }
}
