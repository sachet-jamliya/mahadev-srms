package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.DocumentType;

import java.time.Instant;

public record DocumentResponse(
        Long id,
        DocumentType documentType,
        /** Meaningful stored name, also used when downloading, e.g. CUST-0001_Kavita-Patel_PAN-Card_20261201-163045.jpg */
        String fileName,
        /** Name of the file as it was on the uploader's device. */
        String originalFileName,
        String contentType,
        long fileSize,
        String remarks,
        String uploadedBy,
        Instant uploadedAt,
        String downloadUrl
) {
}
