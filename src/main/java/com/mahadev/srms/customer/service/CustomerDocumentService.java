package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.customer.dto.DocumentResponse;
import com.mahadev.srms.customer.entity.ActivityType;
import com.mahadev.srms.customer.entity.Customer;
import com.mahadev.srms.customer.entity.CustomerDocument;
import com.mahadev.srms.customer.entity.DocumentType;
import com.mahadev.srms.customer.repository.CustomerDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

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
        customerService.getEntity(customerId);
        return documentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(CustomerMapper::toResponse).toList();
    }

    @Transactional
    public DocumentResponse upload(Long customerId, DocumentType type, MultipartFile file, String remarks, String uploadedBy) {
        Customer customer = customerService.getEntity(customerId);
        String storedName = storage.store(file);
        // If the database insert fails, remove the file that was just written.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    storage.delete(storedName);
                }
            }
        });

        CustomerDocument document = new CustomerDocument();
        document.setCustomer(customer);
        document.setDocumentType(type);
        document.setOriginalFileName(safeFileName(file.getOriginalFilename()));
        document.setStoredFileName(storedName);
        document.setContentType(file.getContentType());
        document.setFileSize(file.getSize());
        document.setRemarks(CustomerMapper.clean(remarks));
        document.setUploadedBy(CustomerMapper.clean(uploadedBy));
        document = documentRepository.save(document);

        activityService.record(customer, ActivityType.DOCUMENT_UPLOADED,
                "Document uploaded: " + type, "DOCUMENT", document.getId());
        return CustomerMapper.toResponse(document);
    }

    @Transactional(readOnly = true)
    public DocumentFile download(Long customerId, Long documentId) {
        CustomerDocument document = load(customerId, documentId);
        return new DocumentFile(storage.load(document.getStoredFileName()),
                document.getContentType(), document.getOriginalFileName());
    }

    @Transactional
    public void delete(Long customerId, Long documentId) {
        CustomerDocument document = load(customerId, documentId);
        String storedName = document.getStoredFileName();
        documentRepository.delete(document);
        activityService.record(document.getCustomer(), ActivityType.DOCUMENT_DELETED,
                "Document deleted: " + document.getDocumentType(), "DOCUMENT", documentId);
        // Remove the file only once the database change is committed.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.delete(storedName);
            }
        });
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
