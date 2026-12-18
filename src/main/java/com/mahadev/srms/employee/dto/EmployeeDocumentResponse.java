package com.mahadev.srms.employee.dto;

import com.mahadev.srms.employee.entity.EmployeeDocument;

import java.time.Instant;

public record EmployeeDocumentResponse(
        Long id,
        EmployeeDocument.Type documentType,
        /** Meaningful stored name, also the download name, e.g. EMP-0001_Ravi-Kumar_PAN-Card_20261218-101500.jpg */
        String fileName,
        String originalFileName,
        String contentType,
        long fileSize,
        Instant uploadedAt,
        /** e.g. /api/employees/1/documents/4/download; add ?inline=true to show it in the browser */
        String downloadUrl
) {
}
