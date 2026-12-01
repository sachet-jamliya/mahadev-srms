package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.storage.StoredFileNames;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

/**
 * Stores uploaded files on the local file system under meaningful names chosen by the server
 * (see {@link StoredFileNames}), never the name the client sent, so uploads cannot escape the storage directory.
 * Stored names are paths relative to the storage root, e.g. "CUST-0001/CUST-0001_Kavita-Patel_PAN-Card_20261201-163045.jpg".
 */
@Service
public class DocumentStorageService {

    /** Allowed upload types mapped to the extension used for the stored file. */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png");

    private final Path root;

    public DocumentStorageService(@Value("${srms.storage.customer-documents-dir:./data/customer-documents}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    /**
     * Validates and saves the file as {@code baseName} + the extension for its type, returning the stored path.
     * If that name is taken (same document uploaded twice in one second) "-2", "-3", ... is added.
     */
    public String store(MultipartFile file, String baseName) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("A non-empty file is required");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new BusinessRuleException("Only PDF, JPG and PNG files are allowed");
        }
        try (InputStream in = file.getInputStream()) {
            String storedName = freeName(baseName, extension);
            Path target = resolve(storedName);
            Files.createDirectories(target.getParent());
            Files.copy(in, target);
            return storedName;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store document", e);
        }
    }

    /** Moves an existing stored file to {@code baseName} (keeping its extension) and returns the new stored path. */
    public String move(String storedName, String baseName) {
        Path source = resolve(storedName);
        try {
            String target = freeName(baseName, StoredFileNames.extensionOf(storedName));
            Path targetPath = resolve(target);
            Files.createDirectories(targetPath.getParent());
            Files.move(source, targetPath);
            return target;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not rename stored file " + storedName, e);
        }
    }

    public boolean exists(String storedName) {
        return Files.isRegularFile(resolve(storedName));
    }

    public Resource load(String storedName) {
        Path path = resolve(storedName);
        if (!Files.isReadable(path)) {
            throw new BusinessRuleException("The document file is missing from storage");
        }
        return new PathResource(path);
    }

    public void delete(String storedName) {
        try {
            Path path = resolve(storedName);
            Files.deleteIfExists(path);
            // Tidy up a customer folder that is now empty.
            Path parent = path.getParent();
            if (!parent.equals(root) && Files.isDirectory(parent)) {
                try (var entries = Files.list(parent)) {
                    if (entries.findAny().isEmpty()) {
                        Files.deleteIfExists(parent);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not delete document", e);
        }
    }

    private String freeName(String baseName, String extension) {
        String candidate = baseName + extension;
        for (int i = 2; Files.exists(resolve(candidate)); i++) {
            candidate = baseName + "-" + i + extension;
        }
        return candidate;
    }

    private Path resolve(String storedName) {
        Path path = root.resolve(storedName).normalize();
        if (!path.startsWith(root) || path.equals(root)) {
            throw new IllegalArgumentException("Invalid document path");
        }
        return path;
    }
}
