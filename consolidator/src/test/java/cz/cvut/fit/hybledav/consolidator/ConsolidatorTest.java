package cz.cvut.fit.hybledav.consolidator;

import cz.cvut.fit.hybledav.Blob;
import cz.cvut.fit.hybledav.Helper;
import cz.cvut.fit.hybledav.LogDir;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.ByteArrayInputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import static cz.cvut.fit.hybledav.decompressor.CompressionUtils.compressGzip;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class ConsolidatorTest {
    private static Consolidator consolidator;
    private static final String url = "http://example.com";

    @AfterEach
    void tearDown() {
        Mockito.clearInvocations(consolidator.client, consolidator.presigner);
    }

    @BeforeAll
    static void beforeAll() throws MalformedURLException {
        consolidator = new Consolidator();

        S3Client mockClient = mock(S3Client.class);
        S3ClientBuilder mockS3ClientBuilder = mock(S3ClientBuilder.class);
        try (MockedStatic<S3Client> client = mockStatic(S3Client.class)) {
            client.when(S3Client::builder).thenReturn(mockS3ClientBuilder);
        }

        ListObjectsV2Response mockListResponse = ListObjectsV2Response.builder()
                .contents(S3Object.builder().key("chunk1").build())
                .build();
        when(mockClient.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(mockListResponse);

        HeadObjectResponse mockHeadResponse = HeadObjectResponse.builder()
                .contentEncoding("none")
                .build();
        when(mockClient.headObject(any(HeadObjectRequest.class))).thenReturn(mockHeadResponse);

        when(mockClient.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenReturn(null);
        consolidator.client = mockClient;

        S3Presigner mockPresigner = mock(S3Presigner.class);
        S3Presigner.Builder mockPresignerBuilder = mock(S3Presigner.Builder.class);
        PresignedGetObjectRequest mockPresignedGetObjectRequest = mock(PresignedGetObjectRequest.class);
        MockedStatic<S3Presigner> presigner = mockStatic(S3Presigner.class);
        presigner.when(S3Presigner::builder).thenReturn(mockPresignerBuilder);
        when(mockPresignerBuilder.build()).thenReturn(mockPresigner);
        when(mockPresigner.presignGetObject(any(Consumer.class))).thenReturn(mockPresignedGetObjectRequest);
        when(mockPresignedGetObjectRequest.url()).thenReturn(new URL(url));
        consolidator.setPresigner(mockPresigner);
    }

    @Test
    void intervalWithOneCompressedItemsShouldNotDecompress() throws Exception {
        ConsolidatorInput consolidatorInput = new ConsolidatorInput();
        consolidatorInput.setBucketName("bucketName");
        consolidatorInput.setFromTimestamp(Instant.now().minus(10, ChronoUnit.SECONDS).toEpochMilli());
        consolidatorInput.setToTimestamp(Instant.now().toEpochMilli());
        consolidatorInput.setPrefix("prefix");
        consolidatorInput.setOutputCompression(true);

        CreateMultipartUploadResponse mockMultipartResponse = CreateMultipartUploadResponse.builder()
                .uploadId("mockUploadId")
                .build();
        when(consolidator.client.createMultipartUpload(any(CreateMultipartUploadRequest.class)))
                .thenReturn(mockMultipartResponse);

        Blob mocked = mock(Blob.class);
        when(mocked.key()).thenReturn("chunk1");
        when(mocked.timestamp()).thenReturn(Instant.now().minus(5, ChronoUnit.SECONDS));
        when(mocked.size()).thenReturn(1L);
        when(mocked.getStream(any(), any())).thenReturn(new ByteArrayInputStream(compressGzip("test")));
        Map<String, Blob> chunks = new HashMap<>();
        chunks.put("chunk1", mocked);

        LogDir logDir = new LogDir(0L, chunks, new ArrayList<>(), "gzip");
        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(any(), any(), any())).thenReturn(logDir);
            assertEquals(consolidator.consolidate(consolidatorInput), new URL(url));
            verify(consolidator.client, times(0)).createMultipartUpload(any(CreateMultipartUploadRequest.class));
            verify(consolidator.client, times(0)).uploadPart(any(UploadPartRequest.class), any(RequestBody.class));
        }
    }

    @Test
    void intervalWithOneCompressedItemsShouldNotDecompressEvenIfOutputCompression() throws Exception {
        ConsolidatorInput consolidatorInput = new ConsolidatorInput();
        consolidatorInput.setBucketName("bucketName");
        consolidatorInput.setFromTimestamp(Instant.now().minus(10, ChronoUnit.SECONDS).toEpochMilli());
        consolidatorInput.setToTimestamp(Instant.now().toEpochMilli());
        consolidatorInput.setPrefix("prefix");
        consolidatorInput.setOutputCompression(false);

        CreateMultipartUploadResponse mockMultipartResponse = CreateMultipartUploadResponse.builder()
                .uploadId("mockUploadId")
                .build();
        when(consolidator.client.createMultipartUpload(any(CreateMultipartUploadRequest.class)))
                .thenReturn(mockMultipartResponse);

        Blob mocked = mock(Blob.class);
        when(mocked.key()).thenReturn("chunk1");
        when(mocked.timestamp()).thenReturn(Instant.now().minus(5, ChronoUnit.SECONDS));
        when(mocked.size()).thenReturn(1L);
        when(mocked.getStream(any(), any())).thenReturn(new ByteArrayInputStream(compressGzip("test")));
        Map<String, Blob> chunks = new HashMap<>();
        chunks.put("chunk1", mocked);

        LogDir logDir = new LogDir(0L, chunks, new ArrayList<>(), "none");
        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(any(), any(), any())).thenReturn(logDir);
            assertEquals(consolidator.consolidate(consolidatorInput), new URL(url));
            verify(consolidator.client, times(0)).createMultipartUpload(any(CreateMultipartUploadRequest.class));
            verify(consolidator.client, times(0)).uploadPart(any(UploadPartRequest.class), any(RequestBody.class));
        }
    }

    @Test
    void noItemsInIntervalShouldThrowException() {
        ConsolidatorInput consolidatorInput = new ConsolidatorInput();
        consolidatorInput.setBucketName("bucketName");
        consolidatorInput.setFromTimestamp(1L);
        consolidatorInput.setToTimestamp(1L);
        consolidatorInput.setPrefix("prefix");

        assertThrows(RuntimeException.class, () -> consolidator.consolidate(consolidatorInput));
    }

    @Test
    void intervalWithOneItemShouldNotCreateUpload() throws MalformedURLException {
        ConsolidatorInput consolidatorInput = new ConsolidatorInput();
        consolidatorInput.setBucketName("bucketName");
        consolidatorInput.setFromTimestamp(Instant.now().minus(10, ChronoUnit.SECONDS).toEpochMilli());
        consolidatorInput.setToTimestamp(Instant.now().toEpochMilli());
        consolidatorInput.setPrefix("prefix");
        consolidatorInput.setOutputCompression(true);

        Map<String, Blob> chunks = new HashMap<>();
        chunks.put("chunk1", new Blob("chunk1", Instant.now().minus(5, ChronoUnit.SECONDS), 1L));
        LogDir logDir = new LogDir(0L, chunks, new ArrayList<>(), "none");

        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(any(), any(), any())).thenReturn(logDir);
            assertEquals(new URL(url), consolidator.consolidate(consolidatorInput));
            verify(consolidator.client, never()).createMultipartUpload(any(CreateMultipartUploadRequest.class));
        }
    }

    @Test
    void intervalWithOneCompressedItemsShouldDecompress() throws Exception {
        ConsolidatorInput consolidatorInput = new ConsolidatorInput();
        consolidatorInput.setBucketName("bucketName");
        consolidatorInput.setFromTimestamp(Instant.now().minus(10, ChronoUnit.SECONDS).toEpochMilli());
        consolidatorInput.setToTimestamp(Instant.now().toEpochMilli());
        consolidatorInput.setPrefix("prefix");
        consolidatorInput.setOutputCompression(false);

        CreateMultipartUploadResponse mockMultipartResponse = CreateMultipartUploadResponse.builder()
                .uploadId("mockUploadId")
                .build();
        when(consolidator.client.createMultipartUpload(any(CreateMultipartUploadRequest.class)))
                .thenReturn(mockMultipartResponse);

        Blob mocked = mock(Blob.class);
        when(mocked.key()).thenReturn("chunk1");
        when(mocked.timestamp()).thenReturn(Instant.now().minus(5, ChronoUnit.SECONDS));
        when(mocked.size()).thenReturn(1L);
        when(mocked.getStream(any(), any())).thenReturn(new ByteArrayInputStream(compressGzip("test")));
        Map<String, Blob> chunks = new HashMap<>();
        chunks.put("chunk1", mocked);

        LogDir logDir = new LogDir(0L, chunks, new ArrayList<>(), "gzip");
        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(any(), any(), any())).thenReturn(logDir);
            assertThrows(RuntimeException.class, () -> consolidator.consolidate(consolidatorInput));
            verify(consolidator.client, times(1)).createMultipartUpload(any(CreateMultipartUploadRequest.class));
            verify(consolidator.client, times(1)).uploadPart(any(UploadPartRequest.class), any(RequestBody.class));
        }
    }

    @Test
    void intervalWithInvalidCompressionShouldThrowException() {
        ConsolidatorInput consolidatorInput = new ConsolidatorInput();
        consolidatorInput.setBucketName("bucketName");
        consolidatorInput.setFromTimestamp(Instant.now().minus(10, ChronoUnit.SECONDS).toEpochMilli());
        consolidatorInput.setToTimestamp(Instant.now().toEpochMilli());
        consolidatorInput.setPrefix("prefix");
        consolidatorInput.setOutputCompression(false);

        Map<String, Blob> chunks = new HashMap<>();
        chunks.put("chunk1", new Blob("chunk1", Instant.now().minus(5, ChronoUnit.SECONDS), 1L));
        LogDir logDir = new LogDir(0L, chunks, new ArrayList<>(), "invalidCompression");

        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(any(), any(), any())).thenReturn(logDir);
            assertThrows(RuntimeException.class, () -> consolidator.consolidate(consolidatorInput));
        }
    }

    @Test
    void intervalWithIOExceptionDuringUploadShouldAbortUpload() {
        ConsolidatorInput consolidatorInput = new ConsolidatorInput();
        consolidatorInput.setBucketName("bucketName");
        consolidatorInput.setFromTimestamp(Instant.now().minus(10, ChronoUnit.SECONDS).toEpochMilli());
        consolidatorInput.setToTimestamp(Instant.now().toEpochMilli());
        consolidatorInput.setPrefix("prefix");
        consolidatorInput.setOutputCompression(false);

        Map<String, Blob> chunks = new HashMap<>();
        chunks.put("chunk1", new Blob("chunk1", Instant.now().minus(5, ChronoUnit.SECONDS), 1L));
        chunks.put("chunk2", new Blob("chunk2", Instant.now().minus(5, ChronoUnit.SECONDS), 1L));
        LogDir logDir = new LogDir(0L, chunks, new ArrayList<>(), "none");
        CreateMultipartUploadResponse mockMultipartResponse = CreateMultipartUploadResponse.builder()
                .uploadId("mockUploadId")
                .build();
        when(consolidator.client.createMultipartUpload(any(CreateMultipartUploadRequest.class)))
                .thenReturn(mockMultipartResponse);

        when(consolidator.client.uploadPart(any(UploadPartRequest.class), any(RequestBody.class)))
                .thenThrow(new RuntimeException("Simulated IOException"));

        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(any(), any(), any())).thenReturn(logDir);
            assertThrows(RuntimeException.class, () -> consolidator.consolidate(consolidatorInput));
            verify(consolidator.client, times(1)).abortMultipartUpload(any(AbortMultipartUploadRequest.class));
        }
    }
}