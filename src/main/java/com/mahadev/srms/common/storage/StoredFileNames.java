package com.mahadev.srms.common.storage;

import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Meaningful names for uploaded files, used both on disk and as the download name:
 * <pre>
 *   CUST-0001/CUST-0001_Kavita-Patel_Aadhaar-Front_20261201-163045.png
 *   CUST-0001/CUST-0001_Kavita-Patel_Insurance_MP09AB4321_20261201-163110.pdf
 * </pre>
 * One folder per customer; the customer code leads because it never changes, the name is for people, the date-time
 * (showroom time) keeps names unique and shows when it was uploaded. Only letters, digits and hyphens are used, so
 * names are safe on every OS and in links. ID numbers (Aadhaar, PAN) are never put in a name.
 * The returned names have no extension; the storage service adds it from the file type.
 */
public final class StoredFileNames {

    private static final ZoneId SHOWROOM_TIME = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    /** Keeps document paths within the 100-character stored-name column. */
    private static final int MAX_NAME_PART = 30;
    private static final int MAX_REFERENCE_PART = 20;

    private StoredFileNames() {
    }

    /** e.g. "CUST-0001/CUST-0001_Kavita-Patel_Aadhaar-Front_20261201-163045" */
    public static String customerFile(String customerCode, String customerName, String document, Instant at) {
        return customerFile(customerCode, customerName, document, null, at);
    }

    /** As {@link #customerFile(String, String, String, Instant)} with a reference such as a registration number. */
    public static String customerFile(String customerCode, String customerName, String document, String reference, Instant at) {
        String code = slug(customerCode, 20, "CUSTOMER");
        StringBuilder name = new StringBuilder(code)
                .append('_').append(slug(customerName, MAX_NAME_PART, "Customer"))
                .append('_').append(slug(document, MAX_NAME_PART, "Document"));
        if (reference != null && !reference.isBlank()) {
            name.append('_').append(slug(reference, MAX_REFERENCE_PART, "Ref"));
        }
        name.append('_').append(STAMP.format(at.atZone(SHOWROOM_TIME)));
        return code + "/" + name;
    }

    /** Same layout for an employee: "EMP-0001/EMP-0001_Ravi-Kumar_Aadhaar-Front_20261218-101500". */
    public static String employeeFile(String employeeCode, String employeeName, String document, Instant at) {
        return customerFile(employeeCode, employeeName, document, null, at);
    }

    /** A name for a generated file (not stored), e.g. "EMP-0001_Ravi-Kumar_Joining-Letter" (no date, no extension). */
    public static String generatedFile(String code, String name, String document) {
        return slug(code, 20, "FILE") + '_' + slug(name, MAX_NAME_PART, "Name") + '_' + slug(document, MAX_NAME_PART, "Document");
    }

    /** "Kavita Patel" -> "Kavita-Patel", "Sürya  K." -> "Surya-K"; never empty, at most {@code max} characters. */
    static String slug(String value, int max, String fallback) {
        if (value == null) {
            return fallback;
        }
        String ascii = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.replaceAll("[^A-Za-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.length() > max) {
            slug = slug.substring(0, max).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? fallback : slug;
    }

    /** The file name part of a stored path, e.g. for the download's Content-Disposition. */
    public static String fileNameOf(String storedPath) {
        return storedPath.substring(storedPath.lastIndexOf('/') + 1);
    }

    /** Lower-case extension including the dot (".pdf"), or "" if none. */
    public static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot).toLowerCase(Locale.ROOT);
    }
}
