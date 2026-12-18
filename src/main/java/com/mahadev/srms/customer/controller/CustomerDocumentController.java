package com.mahadev.srms.customer.controller;

import com.mahadev.srms.customer.dto.DocumentResponse;
import com.mahadev.srms.customer.entity.DocumentType;
import com.mahadev.srms.customer.service.CustomerDocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/customers/{customerId}/documents")
@RequiredArgsConstructor
public class CustomerDocumentController {

    private final CustomerDocumentService documentService;

    @GetMapping
    public List<DocumentResponse> list(@PathVariable Long customerId) {
        log.debug("GET documents of customer {}", customerId);
        return documentService.list(customerId);
    }

    /** Uploads a PDF, JPG or PNG as multipart/form-data. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@PathVariable Long customerId,
                                   @RequestParam DocumentType documentType,
                                   @RequestPart("file") MultipartFile file,
                                   @RequestParam(required = false) String remarks,
                                   @RequestParam(required = false) String uploadedBy) {
        log.debug("POST document {} for customer {} ({} bytes)", documentType, customerId, file.getSize());
        return documentService.upload(customerId, documentType, file, remarks, uploadedBy);
    }

    /** Returns the file; add {@code ?inline=true} to preview it in the browser instead of downloading. */
    @GetMapping("/{documentId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long customerId, @PathVariable Long documentId,
                                             @RequestParam(defaultValue = "false") boolean inline) {
        log.debug("GET document {} of customer {} (inline {})", documentId, customerId, inline);
        CustomerDocumentService.DocumentFile file = documentService.download(customerId, documentId);
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.resource());
    }

    @DeleteMapping("/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long customerId, @PathVariable Long documentId) {
        log.debug("DELETE document {} of customer {}", documentId, customerId);
        documentService.delete(customerId, documentId);
    }
}
