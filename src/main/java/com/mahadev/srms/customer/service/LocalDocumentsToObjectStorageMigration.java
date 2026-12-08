package com.mahadev.srms.customer.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * When a server switches from local storage to Object Storage, copies the documents already on its disk into the
 * bucket on the first start, so nothing goes missing. Local files are left in place as a fallback. After a complete
 * copy a marker file is written in the local folder and later starts skip this step.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(name = "srms.storage.type", havingValue = "oci")
@RequiredArgsConstructor
public class LocalDocumentsToObjectStorageMigration implements ApplicationRunner {

    static final String MARKER = ".copied-to-object-storage";

    private final OciDocumentStorageService storage;

    @Value("${srms.storage.customer-documents-dir:./data/customer-documents}")
    private String localDirectory;

    @Override
    public void run(ApplicationArguments args) throws IOException {
        Path root = Path.of(localDirectory).toAbsolutePath().normalize();
        if (!Files.isDirectory(root) || Files.exists(root.resolve(MARKER))) {
            return;
        }
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(Files::isRegularFile)
                    .filter(file -> !file.getFileName().toString().startsWith("."))
                    .toList();
        }
        if (files.isEmpty()) {
            return;
        }

        Set<String> inBucket = storage.listNames();
        int copied = 0;
        int failed = 0;
        for (Path file : files) {
            String name = root.relativize(file).toString().replace('\\', '/');
            if (inBucket.contains(name)) {
                continue;
            }
            try {
                storage.upload(name, file);
                copied++;
            } catch (RuntimeException | IOException e) {
                failed++;
                log.error("Could not copy {} to Object Storage", name, e);
            }
        }

        if (failed == 0) {
            Files.writeString(root.resolve(MARKER), "Copied %d of %d files to Object Storage at %s%n"
                    .formatted(copied, files.size(), Instant.now()));
            log.info("Copied {} local document(s) to Object Storage ({} were already there)", copied,
                    files.size() - copied);
        } else {
            log.warn("Copied {} local document(s) to Object Storage, {} failed; will retry on next start", copied, failed);
        }
    }
}
