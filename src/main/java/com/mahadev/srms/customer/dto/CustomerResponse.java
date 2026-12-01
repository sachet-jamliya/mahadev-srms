package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.CustomerStatus;
import com.mahadev.srms.customer.entity.CustomerType;
import com.mahadev.srms.customer.entity.RelationType;

import java.time.Instant;
import java.time.LocalDate;

public record CustomerResponse(
        Long id,
        String customerCode,
        String fullName,
        String primaryMobile,
        String alternateMobile,
        RelationType relationType,
        String relativeName,
        String email,
        LocalDate dateOfBirth,
        CustomerType customerType,
        String businessName,
        String gstin,
        CustomerStatus status,
        LocalDate customerSince,
        AddressResponse primaryAddress,
        Instant createdAt,
        Instant updatedAt
) {
}
