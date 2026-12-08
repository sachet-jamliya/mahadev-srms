package com.mahadev.srms.customer.service;

import com.mahadev.srms.common.exception.BusinessRuleException;
import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorage;
import com.oracle.bmc.objectstorage.model.ListObjects;
import com.oracle.bmc.objectstorage.model.ObjectSummary;
import com.oracle.bmc.objectstorage.requests.DeleteObjectRequest;
import com.oracle.bmc.objectstorage.requests.GetObjectRequest;
import com.oracle.bmc.objectstorage.requests.HeadObjectRequest;
import com.oracle.bmc.objectstorage.requests.ListObjectsRequest;
import com.oracle.bmc.objectstorage.requests.PutObjectRequest;
import com.oracle.bmc.objectstorage.responses.GetObjectResponse;
import com.oracle.bmc.objectstorage.responses.ListObjectsResponse;
import com.oracle.bmc.objectstorage.responses.PutObjectResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OciDocumentStorageServiceTest {

    ObjectStorage client;
    OciDocumentStorageService storage;

    @BeforeEach
    void setUp() {
        client = mock(ObjectStorage.class);
        storage = new OciDocumentStorageService(client, "ns", "bucket");
    }

    private static BmcException error(int status) {
        return new BmcException(status, "Code", "message", "request-id");
    }

    @Test
    void storesUnderServerChosenNameAndNeverOverwrites() {
        when(client.putObject(any())).thenThrow(error(412)).thenReturn(PutObjectResponse.builder().build());
        MockMultipartFile file = new MockMultipartFile("file", "../../evil.jpg", "image/jpeg", new byte[]{1, 2, 3});

        String name = storage.store(file, "CUST-0001/CUST-0001_Kavita-Patel_PAN-Card_20261201-163045");

        assertThat(name).isEqualTo("CUST-0001/CUST-0001_Kavita-Patel_PAN-Card_20261201-163045-2.jpg");
        ArgumentCaptor<PutObjectRequest> put = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(client, times(2)).putObject(put.capture());
        PutObjectRequest last = put.getValue();
        assertThat(last.getNamespaceName()).isEqualTo("ns");
        assertThat(last.getBucketName()).isEqualTo("bucket");
        assertThat(last.getIfNoneMatch()).isEqualTo("*");
        assertThat(last.getContentType()).isEqualTo("image/jpeg");
        assertThat(last.getContentLength()).isEqualTo(3L);
    }

    @Test
    void rejectsDisallowedTypesBeforeTouchingTheBucket() {
        MockMultipartFile file = new MockMultipartFile("file", "a.exe", "application/octet-stream", new byte[]{1});
        assertThatThrownBy(() -> storage.store(file, "CUST-0001/x")).isInstanceOf(BusinessRuleException.class);
        verify(client, times(0)).putObject(any());
    }

    @Test
    void loadReturnsContentAndReportsMissingFiles() throws Exception {
        when(client.getObject(any(GetObjectRequest.class))).thenReturn(
                GetObjectResponse.builder().inputStream(new ByteArrayInputStream(new byte[]{7, 8})).build());
        assertThat(storage.load("CUST-0001/a.pdf").getContentAsByteArray()).containsExactly(7, 8);

        when(client.getObject(any(GetObjectRequest.class))).thenThrow(error(404));
        assertThatThrownBy(() -> storage.load("CUST-0001/b.pdf"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void existsAndDeleteTreatNotFoundAsAbsent() {
        when(client.headObject(any(HeadObjectRequest.class))).thenThrow(error(404));
        assertThat(storage.exists("CUST-0001/a.pdf")).isFalse();

        when(client.deleteObject(any(DeleteObjectRequest.class))).thenThrow(error(404));
        storage.delete("CUST-0001/a.pdf"); // no exception
    }

    @Test
    void otherErrorsBecomeAClearFailure() {
        when(client.headObject(any(HeadObjectRequest.class))).thenThrow(error(500));
        assertThatThrownBy(() -> storage.exists("CUST-0001/a.pdf"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void refusesPathsThatCouldEscape() {
        assertThatThrownBy(() -> storage.load("../secret")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.delete("/etc/passwd")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.exists("CUST-0001/../../x")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void migrationCopiesOnlyMissingFilesThenWritesMarker(@TempDir Path dir) throws Exception {
        Files.createDirectories(dir.resolve("CUST-0001"));
        Files.write(dir.resolve("CUST-0001/already.jpg"), new byte[]{1});
        Files.write(dir.resolve("CUST-0001/new.pdf"), new byte[]{2, 3});
        when(client.listObjects(any(ListObjectsRequest.class))).thenReturn(ListObjectsResponse.builder()
                .listObjects(ListObjects.builder()
                        .objects(List.of(ObjectSummary.builder().name("CUST-0001/already.jpg").build()))
                        .build())
                .build());
        when(client.putObject(any())).thenReturn(PutObjectResponse.builder().build());

        LocalDocumentsToObjectStorageMigration migration = new LocalDocumentsToObjectStorageMigration(storage);
        ReflectionTestUtils.setField(migration, "localDirectory", dir.toString());
        migration.run(null);

        ArgumentCaptor<PutObjectRequest> put = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(client, times(1)).putObject(put.capture());
        assertThat(put.getValue().getObjectName()).isEqualTo("CUST-0001/new.pdf");
        assertThat(put.getValue().getContentType()).isEqualTo("application/pdf");
        assertThat(dir.resolve(LocalDocumentsToObjectStorageMigration.MARKER)).exists();

        // A second start does nothing.
        migration.run(null);
        verify(client, times(1)).listObjects(any(ListObjectsRequest.class));
    }
}
