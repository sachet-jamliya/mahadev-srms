package com.mahadev.srms.customer.dto;

final class CustomerPatterns {

    /** Indian 10-digit mobile number. */
    static final String MOBILE = "^[6-9][0-9]{9}$";
    static final String MOBILE_MESSAGE = "must be a 10-digit Indian mobile number";

    /** 15-character GSTIN, e.g. 23ABCDE1234F1Z5. */
    static final String GSTIN = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$";
    static final String GSTIN_MESSAGE = "must be a valid 15-character GSTIN in upper case";

    private CustomerPatterns() {
    }
}
