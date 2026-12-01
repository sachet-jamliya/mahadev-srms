package com.mahadev.srms.invoice.dto;

import com.mahadev.srms.invoice.entity.InvoiceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record InvoiceResponse(
        Long id,
        String invoiceNumber,
        LocalDate invoiceDate,
        InvoiceStatus status,
        Long customerId,
        Long vehicleId,
        String customerCode,
        String customerName,
        String relationLabel,
        String relativeName,
        String customerMobile,
        String customerEmail,
        String businessName,
        String customerGstin,
        String billingAddress,
        String modelName,
        String color,
        String vehicleCategory,
        Integer manufactureYear,
        String chassisNumber,
        String motorNumber,
        String batteryNumber,
        String chargerNumber,
        String registrationNumber,
        String batteryDescription,
        Integer motorPowerWatts,
        LocalDate vehicleWarrantyUntil,
        LocalDate batteryWarrantyUntil,
        BigDecimal exShowroomPrice,
        BigDecimal gstRate,
        BigDecimal taxableValue,
        BigDecimal cgstAmount,
        BigDecimal sgstAmount,
        BigDecimal registrationCharges,
        BigDecimal insuranceAmount,
        BigDecimal accessoriesAmount,
        BigDecimal discount,
        BigDecimal grandTotal,
        String paymentMode,
        String remarks,
        Instant cancelledAt,
        String cancelReason,
        /** Relative URL of the PDF, e.g. /api/invoices/7/pdf */
        String pdfUrl,
        Instant createdAt
) {
}
