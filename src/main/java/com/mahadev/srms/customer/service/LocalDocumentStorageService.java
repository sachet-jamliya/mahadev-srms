package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.storage.StoredFileNames;
import com.mahadev.srms.common.storage.UploadedFileTypes;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Keeps documents on the local file system (development machines and Docker installs without Object Storage).
 * Stored names are resolved inside the storage directory only, so uploads cannot escape it.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "srms.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalDocumentStorageService implements DocumentStorageService {

    private final Path root;

    public LocalDocumentStorageService(@Value("${srms.storage.customer-documents-dir:./data/customer-documents}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
        log.info("Documents are stored on local disk in {}", root);
    }

    @Override
    public String store(MultipartFile file, String baseName) {
        String extension = UploadedFileTypes.validatedExtension(file);
        try (InputStream in = file.getInputStream()) {
            String storedName = freeName(baseName, extension);
            Path target = resolve(storedName);
            Files.createDirectories(target.getParent());
            Files.copy(in, target);
            log.debug("Stored document file on local disk ({} bytes)", file.getSize());
            return storedName;
        } catch (IOException e) {
            log.error("Could not store document file on local disk", e);
            throw new UncheckedIOException("Could not store document", e);
        }
    }

    @Override
    public String move(String storedName, String baseName) {
        Path source = resolve(storedName);
        try {
            String target = freeName(baseName, StoredFileNames.extensionOf(storedName));
            Path targetPath = resolve(target);
            Files.createDirectories(targetPath.getParent());
            Files.move(source, targetPath);
            log.debug("Renamed stored document file on local disk");
            return target;
        } catch (IOException e) {
            log.error("Could not rename stored document file on local disk", e);
            throw new UncheckedIOException("Could not rename stored file " + storedName, e);
        }
    }

    @Override
    public boolean exists(String storedName) {
        return Files.isRegularFile(resolve(storedName));
    }

    @Override
    public Resource load(String storedName) {
        Path path = resolve(storedName);
        if (!Files.isReadable(path)) {
            log.debug("Document file is missing or unreadable on local disk");
            throw new BusinessRuleException("The document file is missing from storage");
        }
        return new PathResource(path);
    }

    @Override
    public void delete(String storedName) {
        try {
            Path path = resolve(storedName);
            boolean deleted = Files.deleteIfExists(path);
            log.debug("Deleted document file on local disk (existed: {})", deleted);
            // Tidy up a customer folder that is now empty.
            Path parent = path.getParent();
            if (!parent.equals(root) && Files.isDirectory(parent)) {
                try (var entries = Files.list(parent)) {
                    if (entries.findAny().isEmpty()) {
                        Files.deleteIfExists(parent);
                        log.debug("Removed empty customer folder on local disk");
                    }
                }
            }
        } catch (IOException e) {
            log.error("Could not delete document file on local disk", e);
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
