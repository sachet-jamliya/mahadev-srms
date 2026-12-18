package com.mahadev.srms.common.storage;

import com.mahadev.srms.common.exception.BusinessRuleException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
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

    /**
     * Checks the upload is a JPEG or PNG image by its declared type and by its first bytes, so a renamed PDF is
     * rejected. Fails with {@code message} otherwise.
     */
    public static void requireJpegOrPng(MultipartFile file, String message) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Choose an image file to upload");
        }
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(4);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
        boolean jpeg = head.length >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF;
        boolean png = head.length == 4 && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G';
        boolean declaredImage = type.equals("image/jpeg") || type.equals("image/jpg") || type.equals("image/png");
        if (!declaredImage || !(jpeg || png)) {
            throw new BusinessRuleException(message);
        }
    }

    /** Some browsers send the non-standard "image/jpg"; the standard type makes downloads display correctly. */
    public static String standardContentType(String contentType) {
        return "image/jpg".equalsIgnoreCase(contentType) ? "image/jpeg" : contentType;
    }
}
