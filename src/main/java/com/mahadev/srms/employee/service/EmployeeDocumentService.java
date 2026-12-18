package com.mahadev.srms.employee.service;

import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.common.storage.StoredFileNames;
import com.mahadev.srms.common.storage.UploadedFileTypes;
import com.mahadev.srms.customer.service.DocumentStorageService;
import com.mahadev.srms.employee.dto.EmployeeDocumentResponse;
import com.mahadev.srms.employee.entity.Employee;
import com.mahadev.srms.employee.entity.EmployeeDocument;
import com.mahadev.srms.employee.repository.EmployeeDocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

/**
 * An employee's photo and KYC card images, kept in the same document storage as customer files (local folder or
 * Oracle Cloud bucket), in a folder per employee such as "EMP-0001/".
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeDocumentService {

    private final EmployeeService employeeService;
    private final EmployeeDocumentRepository documentRepository;
    private final DocumentStorageService storage;

    public record DocumentFile(Resource resource, String contentType, String fileName) {
    }

    @Transactional(readOnly = true)
    public List<EmployeeDocumentResponse> list(Long employeeId) {
        employeeService.getEntity(employeeId);
        return documentRepository.findByEmployeeIdOrderByDocumentTypeAsc(employeeId).stream()
                .map(EmployeeDocumentService::toResponse).toList();
    }

    /** Saves a JPEG/PNG image; an earlier image of the same type is replaced. */
    @Transactional
    public EmployeeDocumentResponse upload(Long employeeId, EmployeeDocument.Type type, MultipartFile file) {
        Employee employee = employeeService.getEntity(employeeId);
        UploadedFileTypes.requireJpegOrPng(file, "Photos and ID card images must be JPEG, JPG or PNG images");
        String storedName = storage.store(file, StoredFileNames.employeeFile(
                employee.getEmployeeCode(), employee.getFullName(), type.fileLabel(), Instant.now()));
        // If the database insert fails, remove the file that was just written.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    storage.delete(storedName);
                }
            }
        });
        for (EmployeeDocument earlier : documentRepository.findByEmployeeIdAndDocumentType(employeeId, type)) {
            documentRepository.delete(earlier);
            deleteFileAfterCommit(earlier.getStoredFileName());
        }

        EmployeeDocument document = new EmployeeDocument();
        document.setEmployee(employee);
        document.setDocumentType(type);
        document.setOriginalFileName(safeFileName(file.getOriginalFilename()));
        document.setStoredFileName(storedName);
        document.setContentType(UploadedFileTypes.standardContentType(file.getContentType()));
        document.setFileSize(file.getSize());
        document = documentRepository.save(document);
        log.info("Employee {} ({}): {} uploaded, {} bytes", employeeId, employee.getEmployeeCode(), type, file.getSize());
        return toResponse(document);
    }

    @Transactional(readOnly = true)
    public DocumentFile download(Long employeeId, Long documentId) {
        return file(find(employeeId, documentId));
    }

    @Transactional(readOnly = true)
    public DocumentFile photo(Long employeeId) {
        return documentRepository.findByEmployeeIdAndDocumentType(employeeId, EmployeeDocument.Type.PHOTO).stream()
                .findFirst().map(this::file)
                .orElseThrow(() -> new ResourceNotFoundException("Photo of employee", employeeId));
    }

    @Transactional
    public void delete(Long employeeId, Long documentId) {
        EmployeeDocument document = find(employeeId, documentId);
        documentRepository.delete(document);
        deleteFileAfterCommit(document.getStoredFileName());
        log.info("Employee {}: {} deleted", employeeId, document.getDocumentType());
    }

    private DocumentFile file(EmployeeDocument d) {
        return new DocumentFile(storage.load(d.getStoredFileName()), d.getContentType(),
                StoredFileNames.fileNameOf(d.getStoredFileName()));
    }

    private void deleteFileAfterCommit(String storedName) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.delete(storedName);
            }
        });
    }

    private EmployeeDocument find(Long employeeId, Long documentId) {
        return documentRepository.findByIdAndEmployeeId(documentId, employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", documentId));
    }

    static EmployeeDocumentResponse toResponse(EmployeeDocument d) {
        return new EmployeeDocumentResponse(d.getId(), d.getDocumentType(), StoredFileNames.fileNameOf(d.getStoredFileName()),
                d.getOriginalFileName(), d.getContentType(), d.getFileSize(), d.getCreatedAt(),
                "/api/employees/" + d.getEmployee().getId() + "/documents/" + d.getId() + "/download");
    }

    private static String safeFileName(String original) {
        String name = StringUtils.getFilename(StringUtils.cleanPath(original == null ? "" : original));
        if (!StringUtils.hasText(name)) {
            return "image";
        }
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }
}
