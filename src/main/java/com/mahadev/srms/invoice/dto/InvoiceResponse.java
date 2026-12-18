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
        /** Printed on the customer copy; for invoices issued before on-road prices were entered, the grand total. */
        BigDecimal onRoadPrice,
        String paymentMode,
        /** Employee who sold the scooter, if recorded. */
        Long soldById,
        String soldByName,
        String remarks,
        Instant cancelledAt,
        String cancelReason,
        /** Relative URL of the RTO copy PDF (ex-showroom price), e.g. /api/invoices/7/pdf?copy=RTO */
        String rtoPdfUrl,
        /** Relative URL of the customer copy PDF (on-road price), e.g. /api/invoices/7/pdf?copy=CUSTOMER */
        String customerPdfUrl,
        Instant createdAt
) {
}
