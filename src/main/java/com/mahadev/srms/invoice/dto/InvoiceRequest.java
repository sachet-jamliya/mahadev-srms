package com.mahadev.srms.invoice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Issues the invoice for a customer's scooter. {@code exShowroomPrice} includes GST and is printed on the RTO copy;
 * {@code onRoadPrice} is the full price agreed with the customer and is printed on the customer copy.
 */
public record InvoiceRequest(
        @NotNull @PastOrPresent LocalDate invoiceDate,
        @NotNull @DecimalMin("1") @Digits(integer = 10, fraction = 2) BigDecimal exShowroomPrice,
        @NotNull @DecimalMin("1") @Digits(integer = 10, fraction = 2) BigDecimal onRoadPrice,
        @Size(max = 30) String paymentMode,
        /** The employee who sold the scooter (optional); must be an active employee. */
        Long soldById,
        @Size(max = 500) String remarks
) {
}
