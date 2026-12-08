package com.mahadev.srms.invoice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Issues the invoice for a customer's scooter. {@code exShowroomPrice} includes GST at {@code gstRate}% (5% for
 * electric vehicles); the other charges are added as entered and the discount is taken off.
 */
public record InvoiceRequest(
        @NotNull @PastOrPresent LocalDate invoiceDate,
        @NotNull @DecimalMin("1") @Digits(integer = 10, fraction = 2) BigDecimal exShowroomPrice,
        @NotNull @DecimalMin("0") @DecimalMax("28") BigDecimal gstRate,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal registrationCharges,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal insuranceAmount,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal accessoriesAmount,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal discount,
        @Size(max = 30) String paymentMode,
        @Size(max = 500) String remarks
) {
}
