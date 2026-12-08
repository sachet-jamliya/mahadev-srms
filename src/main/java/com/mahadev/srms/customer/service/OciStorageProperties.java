package com.mahadev.srms.customer.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Oracle Cloud Object Storage bucket for documents (used when srms.storage.type=oci).
 * The app signs in as the VM it runs on (instance principal), so no keys are configured here.
 *
 * @param namespace the tenancy's Object Storage namespace, shown on the bucket's page (e.g. "bmlwyu2lhu1q")
 * @param bucket    the bucket name
 * @param region    optional region id such as "ap-mumbai-1"; defaults to the VM's own region
 */
@ConfigurationProperties(prefix = "srms.storage.oci")
public record OciStorageProperties(String namespace, String bucket, String region) {

    public OciStorageProperties {
        if (namespace == null || namespace.isBlank() || bucket == null || bucket.isBlank()) {
            throw new IllegalStateException(
                    "srms.storage.type=oci needs OCI_STORAGE_NAMESPACE and OCI_STORAGE_BUCKET to be set");
        }
        namespace = namespace.trim();
        bucket = bucket.trim();
        region = region == null || region.isBlank() ? null : region.trim();
    }
}
