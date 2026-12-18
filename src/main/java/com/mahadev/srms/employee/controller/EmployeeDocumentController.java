package com.mahadev.srms.employee.controller;

import com.mahadev.srms.employee.dto.EmployeeDocumentResponse;
import com.mahadev.srms.employee.entity.EmployeeDocument;
import com.mahadev.srms.employee.service.EmployeeDocumentService;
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

/** An employee's photo and Aadhaar/PAN images (JPEG or PNG, one of each type). */
@Slf4j
@RestController
@RequestMapping("/api/employees/{employeeId}")
@RequiredArgsConstructor
public class EmployeeDocumentController {

    private final EmployeeDocumentService documentService;

    @GetMapping("/documents")
    public List<EmployeeDocumentResponse> list(@PathVariable Long employeeId) {
        return documentService.list(employeeId);
    }

    /** Uploads a JPEG/PNG as multipart/form-data; replaces an earlier image of the same type. */
    @PostMapping(path = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeDocumentResponse upload(@PathVariable Long employeeId,
                                           @RequestParam EmployeeDocument.Type documentType,
                                           @RequestPart("file") MultipartFile file) {
        log.debug("POST {} for employee {} ({} bytes)", documentType, employeeId, file.getSize());
        return documentService.upload(employeeId, documentType, file);
    }

    /** Returns the image; add {@code ?inline=true} to show it in the browser instead of downloading. */
    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long employeeId, @PathVariable Long documentId,
                                             @RequestParam(defaultValue = "false") boolean inline) {
        return file(documentService.download(employeeId, documentId), inline);
    }

    /** The employee's photo, shown in the browser. */
    @GetMapping("/photo")
    public ResponseEntity<Resource> photo(@PathVariable Long employeeId) {
        return file(documentService.photo(employeeId), true);
    }

    @DeleteMapping("/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long employeeId, @PathVariable Long documentId) {
        documentService.delete(employeeId, documentId);
    }

    private static ResponseEntity<Resource> file(EmployeeDocumentService.DocumentFile file, boolean inline) {
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(file.fileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.resource());
    }
}
