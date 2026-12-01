package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.DocumentType;

import java.time.Instant;

public record DocumentResponse(
        Long id,
        DocumentType documentType,
        String originalFileName,
        String contentType,
        long fileSize,
        String remarks,
        String uploadedBy,
        Instant uploadedAt,
        String downloadUrl
) {
}
