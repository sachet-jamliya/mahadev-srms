package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.storage.StoredFileNames;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Where uploaded customer documents and insurance copies are kept. Files are saved under meaningful names chosen by
 * the server (see {@link StoredFileNames}), never the name the client sent. A stored name is a relative path such
 * as "CUST-0001/CUST-0001_Kavita-Patel_PAN-Card_20261201-163045.jpg".
 * <p>
 * Two implementations, chosen with {@code srms.storage.type}:
 * {@code local} (default) keeps files on disk; {@code oci} keeps them in an Oracle Cloud Object Storage bucket.
 */
public interface DocumentStorageService {

    /**
     * Validates and saves the file as {@code baseName} + the extension for its type, returning the stored name.
     * If that name is taken (same document uploaded twice in one second) "-2", "-3", ... is added.
     */
    String store(MultipartFile file, String baseName);

    /** Renames an existing stored file to {@code baseName} (keeping its extension) and returns the new stored name. */
    String move(String storedName, String baseName);

    boolean exists(String storedName);

    /** The file's content; fails with a "missing from storage" message if it is not there. */
    Resource load(String storedName);

    /** Deletes the file; does nothing if it is already gone. */
    void delete(String storedName);
}
