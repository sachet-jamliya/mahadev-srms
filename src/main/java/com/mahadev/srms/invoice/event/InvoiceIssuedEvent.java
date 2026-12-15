package com.mahadev.srms.invoice.event;

/** Published when an invoice is issued; listeners run once the invoice is saved (after commit). */
public record InvoiceIssuedEvent(Long invoiceId) {
}