package com.mahadev.srms.workshop.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** One part line on a job; {@code underWarranty} parts are listed at ₹0. */
public record ServicePartRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 50) String partNumber,
        @NotNull @Min(1) @Max(999) Integer quantity,
        @NotNull @DecimalMin("0") @DecimalMax("9999999") BigDecimal unitPrice,
        /** Null means not under warranty. */
        Boolean underWarranty
) {
}
