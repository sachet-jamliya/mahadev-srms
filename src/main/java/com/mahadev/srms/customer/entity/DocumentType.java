package com.mahadev.srms.customer.entity;

public enum DocumentType {
    AADHAAR, PAN, DRIVING_LICENCE, ADDRESS_PROOF, GST_CERTIFICATE, OTHER,

    /** KYC photos taken at onboarding: JPEG/PNG only, at most one of each per customer. */
    AADHAAR_FRONT, AADHAAR_BACK, PAN_FRONT;

    /** Human label, e.g. for the activity timeline: "Aadhaar card (front)". */
    public String displayName() {
        return switch (this) {
            case AADHAAR -> "Aadhaar card";
            case PAN -> "PAN card";
            case DRIVING_LICENCE -> "Driving licence";
            case ADDRESS_PROOF -> "Address proof";
            case GST_CERTIFICATE -> "GST certificate";
            case OTHER -> "Document";
            case AADHAAR_FRONT -> "Aadhaar card (front)";
            case AADHAAR_BACK -> "Aadhaar card (back)";
            case PAN_FRONT -> "PAN card";
        };
    }

    /** The document part of a stored file name, e.g. "Aadhaar-Front". */
    public String fileLabel() {
        return switch (this) {
            case AADHAAR -> "Aadhaar";
            case PAN, PAN_FRONT -> "PAN-Card";
            case DRIVING_LICENCE -> "Driving-Licence";
            case ADDRESS_PROOF -> "Address-Proof";
            case GST_CERTIFICATE -> "GST-Certificate";
            case OTHER -> "Document";
            case AADHAAR_FRONT -> "Aadhaar-Front";
            case AADHAAR_BACK -> "Aadhaar-Back";
        };
    }

    /** True for the KYC photo types, which accept images only and replace any earlier upload of the same type. */
    public boolean isKycImage() {
        return this == AADHAAR_FRONT || this == AADHAAR_BACK || this == PAN_FRONT;
    }
}
