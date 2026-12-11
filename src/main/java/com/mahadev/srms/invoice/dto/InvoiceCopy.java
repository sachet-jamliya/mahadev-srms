package com.mahadev.srms.invoice.dto;

/** The two printed copies of one invoice (same number, same details); they differ only in the price shown. */
public enum InvoiceCopy {
    /** For vehicle registration: shows the ex-showroom price (incl. GST). */
    RTO("RTO copy", "RTO"),
    /** For the buyer: shows the on-road price. */
    CUSTOMER("Customer copy", "Customer");

    private final String label;
    private final String fileSuffix;

    InvoiceCopy(String label, String fileSuffix) {
        this.label = label;
        this.fileSuffix = fileSuffix;
    }

    /** Printed on the bill, e.g. "RTO copy". */
    public String label() {
        return label;
    }

    /** Added to the file name, e.g. MEV-2026-27-0001-RTO.pdf. */
    public String fileSuffix() {
        return fileSuffix;
    }
}
