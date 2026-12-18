package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.storage.StoredFileNames;
import com.mahadev.srms.common.storage.UploadedFileTypes;
import com.oracle.bmc.auth.InstancePrincipalsAuthenticationDetailsProvider;
import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorage;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.model.ObjectSummary;
import com.oracle.bmc.objectstorage.model.RenameObjectDetails;
import com.oracle.bmc.objectstorage.requests.DeleteObjectRequest;
import com.oracle.bmc.objectstorage.requests.GetObjectRequest;
import com.oracle.bmc.objectstorage.requests.HeadObjectRequest;
import com.oracle.bmc.objectstorage.requests.ListObjectsRequest;
import com.oracle.bmc.objectstorage.requests.PutObjectRequest;
import com.oracle.bmc.objectstorage.requests.RenameObjectRequest;
import com.oracle.bmc.objectstorage.responses.GetObjectResponse;
import com.oracle.bmc.objectstorage.responses.ListObjectsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * Keeps documents in a private Oracle Cloud Object Storage bucket. The object name is the stored name, so a bucket
 * looks like the local folder ("CUST-0001/CUST-0001_Kavita-Patel_PAN-Card_....jpg"). Files are only ever served
 * through the app after login; the bucket itself is never public.
 * <p>
 * The app authenticates as the VM it runs on (instance principal): a dynamic group containing the VM and a policy
 * allowing it to manage objects in this bucket are all that is needed, and no keys are stored anywhere.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "srms.storage.type", havingValue = "oci")
@EnableConfigurationProperties(OciStorageProperties.class)
public class OciDocumentStorageService implements DocumentStorageService, DisposableBean {

    private static final int MAX_NAME_ATTEMPTS = 50;
    private static final int PRECONDITION_FAILED = 412;
    private static final int NOT_FOUND = 404;

    private final ObjectStorage client;
    private final String namespace;
    private final String bucket;

    @Autowired
    public OciDocumentStorageService(OciStorageProperties properties) {
        this(createClient(properties), properties.namespace(), properties.bucket());
        log.info("Documents are stored in Object Storage bucket '{}' (namespace {})", bucket, namespace);
    }

    OciDocumentStorageService(ObjectStorage client, String namespace, String bucket) {
        this.client = client;
        this.namespace = namespace;
        this.bucket = bucket;
    }

    private static ObjectStorage createClient(OciStorageProperties properties) {
        InstancePrincipalsAuthenticationDetailsProvider auth = InstancePrincipalsAuthenticationDetailsProvider.builder().build();
        ObjectStorageClient client = ObjectStorageClient.builder().build(auth);
        if (properties.region() != null) {
            client.setRegion(properties.region());
        } else {
            client.setRegion(auth.getRegion());
        }
        return client;
    }

    @Override
    public String store(MultipartFile file, String baseName) {
        String extension = UploadedFileTypes.validatedExtension(file);
        String contentType = UploadedFileTypes.contentTypeOf(extension);
        for (int attempt = 1; attempt <= MAX_NAME_ATTEMPTS; attempt++) {
            String candidate = candidate(baseName, extension, attempt);
            try (InputStream in = file.getInputStream()) {
                put(candidate, in, file.getSize(), contentType);
                log.debug("Stored document in bucket '{}' ({} bytes, attempt {})", bucket, file.getSize(), attempt);
                return candidate;
            } catch (BmcException e) {
                if (e.getStatusCode() != PRECONDITION_FAILED) {
                    throw failure("store", candidate, e);
                }
                // Name already taken: try the next one.
                log.debug("Object name taken in bucket '{}', trying the next one (attempt {})", bucket, attempt);
            } catch (IOException e) {
                log.error("Could not read the uploaded file", e);
                throw new UncheckedIOException("Could not read the uploaded file", e);
            }
        }
        throw new IllegalStateException("No free document name for " + baseName);
    }

    @Override
    public String move(String storedName, String baseName) {
        checkName(storedName);
        String extension = StoredFileNames.extensionOf(storedName);
        for (int attempt = 1; attempt <= MAX_NAME_ATTEMPTS; attempt++) {
            String candidate = candidate(baseName, extension, attempt);
            try {
                client.renameObject(RenameObjectRequest.builder()
                        .namespaceName(namespace).bucketName(bucket)
                        .renameObjectDetails(RenameObjectDetails.builder()
                                .sourceName(storedName).newName(candidate).newObjIfNoneMatchETag("*").build())
                        .build());
                log.debug("Renamed object in bucket '{}' (attempt {})", bucket, attempt);
                return candidate;
            } catch (BmcException e) {
                if (e.getStatusCode() != PRECONDITION_FAILED) {
                    throw failure("rename", storedName, e);
                }
            }
        }
        throw new IllegalStateException("No free document name for " + baseName);
    }

    @Override
    public boolean exists(String storedName) {
        checkName(storedName);
        try {
            client.headObject(HeadObjectRequest.builder()
                    .namespaceName(namespace).bucketName(bucket).objectName(storedName).build());
            return true;
        } catch (BmcException e) {
            if (e.getStatusCode() == NOT_FOUND) {
                return false;
            }
            throw failure("check", storedName, e);
        }
    }

    @Override
    public Resource load(String storedName) {
        checkName(storedName);
        GetObjectResponse response;
        try {
            response = client.getObject(GetObjectRequest.builder()
                    .namespaceName(namespace).bucketName(bucket).objectName(storedName).build());
        } catch (BmcException e) {
            if (e.getStatusCode() == NOT_FOUND) {
                log.debug("Document object is missing from bucket '{}'", bucket);
                throw new BusinessRuleException("The document file is missing from storage");
            }
            throw failure("read", storedName, e);
        }
        // Uploads are at most 5 MB, so reading into memory is fine and gives downloads a known length.
        try (InputStream in = response.getInputStream()) {
            byte[] bytes = in.readAllBytes();
            log.debug("Read document from bucket '{}' ({} bytes)", bucket, bytes.length);
            return new ByteArrayResource(bytes);
        } catch (IOException e) {
            log.error("Could not read a document from bucket '{}'", bucket, e);
            throw new UncheckedIOException("Could not read document " + storedName, e);
        }
    }

    @Override
    public void delete(String storedName) {
        checkName(storedName);
        try {
            client.deleteObject(DeleteObjectRequest.builder()
                    .namespaceName(namespace).bucketName(bucket).objectName(storedName).build());
            log.debug("Deleted document from bucket '{}'", bucket);
        } catch (BmcException e) {
            if (e.getStatusCode() != NOT_FOUND) {
                throw failure("delete", storedName, e);
            }
            log.debug("Document to delete was already gone from bucket '{}'", bucket);
        }
    }

    /** Names of every object in the bucket (used by the one-time copy of files from local disk). */
    Set<String> listNames() {
        Set<String> names = new HashSet<>();
        String start = null;
        do {
            ListObjectsResponse response = client.listObjects(ListObjectsRequest.builder()
                    .namespaceName(namespace).bucketName(bucket).start(start).limit(1000).build());
            for (ObjectSummary summary : response.getListObjects().getObjects()) {
                names.add(summary.getName());
            }
            start = response.getListObjects().getNextStartWith();
        } while (start != null);
        log.debug("Listed {} objects in bucket '{}'", names.size(), bucket);
        return names;
    }

    /** Uploads a local file under the given stored name, overwriting nothing that is already there. */
    void upload(String storedName, Path file) throws IOException {
        checkName(storedName);
        try (InputStream in = Files.newInputStream(file)) {
            put(storedName, in, Files.size(file), UploadedFileTypes.contentTypeOf(storedName));
            log.debug("Copied local document to bucket '{}'", bucket);
        } catch (BmcException e) {
            if (e.getStatusCode() != PRECONDITION_FAILED) {
                throw failure("copy", storedName, e);
            }
            log.debug("Document already in bucket '{}', copy skipped", bucket);
        }
    }

    private void put(String name, InputStream in, long length, String contentType) {
        checkName(name);
        client.putObject(PutObjectRequest.builder()
                .namespaceName(namespace).bucketName(bucket).objectName(name)
                .contentType(contentType).contentLength(length)
                .ifNoneMatch("*") // never overwrite an existing document
                .putObjectBody(in)
                .build());
    }

    private static String candidate(String baseName, String extension, int attempt) {
        return attempt == 1 ? baseName + extension : baseName + "-" + attempt + extension;
    }

    /** Stored names are relative paths made by the server; refuse anything that could point elsewhere. */
    private static void checkName(String storedName) {
        if (storedName == null || storedName.isBlank() || storedName.startsWith("/") || storedName.contains("\\")
                || storedName.equals("..") || storedName.startsWith("../") || storedName.contains("/../")
                || storedName.endsWith("/..")) {
            throw new IllegalArgumentException("Invalid document path");
        }
    }

    private static IllegalStateException failure(String action, String name, BmcException e) {
        // Object names carry the customer's name after the code ("CUST-0001/CUST-0001_<name>_..."), so only the
        // customer folder is logged.
        String folder = name == null || name.indexOf('/') < 0 ? "?" : name.substring(0, name.indexOf('/'));
        log.error("Object Storage could not {} a document of {}: {} {}", action, folder, e.getStatusCode(), e.getServiceCode());
        return new IllegalStateException("Document storage is not available right now (" + e.getStatusCode() + ")", e);
    }

    @Override
    public void destroy() throws Exception {
        client.close();
    }
}
