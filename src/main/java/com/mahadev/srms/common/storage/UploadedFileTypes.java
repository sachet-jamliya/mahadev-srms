package com.mahadev.srms.common.storage;

import com.mahadev.srms.common.exception.BusinessRuleException;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Map;

/** The upload types SRMS accepts, and the extension each one is stored with. */
public final class UploadedFileTypes {

    private static final Map<String, String> EXTENSIONS = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png");

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            ".pdf", "application/pdf",
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".png", "image/png");

    private UploadedFileTypes() {
    }

    /** Checks the upload is a non-empty PDF, JPG or PNG and returns the extension to store it with. */
    public static String validatedExtension(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("A non-empty file is required");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        String extension = EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new BusinessRuleException("Only PDF, JPG and PNG files are allowed");
        }
        return extension;
    }

    /** Content type for a stored name such as "CUST-0001/...jpg"; application/octet-stream if unknown. */
    public static String contentTypeOf(String storedName) {
        int dot = storedName.lastIndexOf('.');
        String extension = dot < 0 ? "" : storedName.substring(dot).toLowerCase(Locale.ROOT);
        return CONTENT_TYPES.getOrDefault(extension, "application/octet-stream");
    }
}
