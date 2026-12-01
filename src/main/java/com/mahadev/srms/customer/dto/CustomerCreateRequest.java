package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.CustomerType;
import com.mahadev.srms.customer.entity.RelationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Creates a customer, optionally with their first (primary) address. */
public record CustomerCreateRequest(
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Pattern(regexp = CustomerPatterns.MOBILE, message = CustomerPatterns.MOBILE_MESSAGE) String primaryMobile,
        @Pattern(regexp = CustomerPatterns.MOBILE, message = CustomerPatterns.MOBILE_MESSAGE) String alternateMobile,
        RelationType relationType,
        @Size(max = 150) String relativeName,
        @Email @Size(max = 150) String email,
        @Past LocalDate dateOfBirth,
        CustomerType customerType,
        @Size(max = 200) String businessName,
        @Pattern(regexp = CustomerPatterns.GSTIN, message = CustomerPatterns.GSTIN_MESSAGE) String gstin,
        @PastOrPresent LocalDate customerSince,
        @Valid AddressRequest address
) {
}
