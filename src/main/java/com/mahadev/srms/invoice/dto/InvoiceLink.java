package com.mahadev.srms.invoice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Minimal invoice info for the customer list's download column. */
public record InvoiceLink(Long id, String invoiceNumber, LocalDate invoiceDate, String modelName, BigDecimal grandTotal,
                          String pdfUrl) {
}
