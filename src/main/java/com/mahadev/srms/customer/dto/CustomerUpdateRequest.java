package com.mahadev.srms.customer.dto;

import com.mahadev.srms.customer.entity.CustomerType;
import com.mahadev.srms.customer.entity.RelationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Full replacement of the editable profile fields. Addresses are managed through their own endpoints. */
public record CustomerUpdateRequest(
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Pattern(regexp = CustomerPatterns.MOBILE, message = CustomerPatterns.MOBILE_MESSAGE) String primaryMobile,
        @Pattern(regexp = CustomerPatterns.MOBILE, message = CustomerPatterns.MOBILE_MESSAGE) String alternateMobile,
        RelationType relationType,
        @Size(max = 150) String relativeName,
        @Email @Size(max = 150) String email,
        @Past LocalDate dateOfBirth,
        @NotNull CustomerType customerType,
        @Size(max = 200) String businessName,
        @Pattern(regexp = CustomerPatterns.GSTIN, message = CustomerPatterns.GSTIN_MESSAGE) String gstin,
        @NotNull @PastOrPresent LocalDate customerSince
) {
}
