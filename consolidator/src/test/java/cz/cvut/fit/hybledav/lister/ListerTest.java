package cz.cvut.fit.hybledav.lister;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class ListerTest {
    private S3Client mockS3Client;
    private Lister lister;

    @BeforeEach
    public void setUp() {
        mockS3Client = mock(S3Client.class);
        lister = new Lister();
        Lister.client = mockS3Client;
    }

    @Test
    public void testGetAllObjects() {
        List<S3Object> s3Objects = Arrays.asList(
                S3Object.builder().key("path1/run1").build(),
                S3Object.builder().key("path1/run2").build(),
                S3Object.builder().key("path2/run3").build(),
                S3Object.builder().key("path3/someotherthing/run1").build(),
                S3Object.builder().key("invalidpath").build()
        );

        ListObjectsV2Response mockResponse = ListObjectsV2Response.builder()
                .contents(s3Objects)
                .build();

        when(mockS3Client.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(mockResponse);

        List<String> result = lister.getAllObjects();
        assertTrue(result.contains("path1"));
        assertTrue(result.contains("path2"));
        assertTrue(result.contains("path3/someotherthing"));
        assertEquals(3, result.size());
    }

    @Test
    public void testGetAllObjects_EmptyBucket() {
        List<S3Object> s3Objects = Collections.emptyList();

        ListObjectsV2Response mockResponse = ListObjectsV2Response.builder()
                .contents(s3Objects)
                .build();

        when(mockS3Client.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(mockResponse);

        List<String> result = lister.getAllObjects();

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    public void testGetAllObjects_SingleObject() {
        List<S3Object> s3Objects = Collections.singletonList(
                S3Object.builder().key("path1/blob1").build()
        );

        ListObjectsV2Response mockResponse = ListObjectsV2Response.builder()
                .contents(s3Objects)
                .build();

        when(mockS3Client.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(mockResponse);

        List<String> result = lister.getAllObjects();
        assertTrue(result.contains("path1"));
    }

    @Test
    public void testGetAllObjects_NestedPaths() {
        List<S3Object> s3Objects = Arrays.asList(
                S3Object.builder().key("path1/subpath1/blob1").build(),
                S3Object.builder().key("path1/subpath1/blob2").build(),
                S3Object.builder().key("path1/subpath2/blob3").build(),
                S3Object.builder().key("path2/subpath1/blob4").build()
        );

        ListObjectsV2Response mockResponse = ListObjectsV2Response.builder()
                .contents(s3Objects)
                .build();

        when(mockS3Client.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(mockResponse);

        List<String> result = lister.getAllObjects();
        assertTrue(result.contains("path1/subpath1"));
        assertTrue(result.contains("path1/subpath2"));
        assertTrue(result.contains("path2/subpath1"));
        assertEquals(3, result.size());
    }

    @Test
    public void testGetAllObjects_InvalidPaths() {
        List<S3Object> s3Objects = Arrays.asList(
                S3Object.builder().key("invalidpath1").build(),
                S3Object.builder().key("invalidpath2").build()
        );

        ListObjectsV2Response mockResponse = ListObjectsV2Response.builder()
                .contents(s3Objects)
                .build();

        when(mockS3Client.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(mockResponse);

        List<String> result = lister.getAllObjects();

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    public void testGetAllObjects_MixedValidAndInvalidPaths() {
        List<S3Object> s3Objects = Arrays.asList(
                S3Object.builder().key("path1/blob1").build(),
                S3Object.builder().key("invalidpath1").build(),
                S3Object.builder().key("path2/blob2").build(),
                S3Object.builder().key("invalidpath2").build()
        );

        ListObjectsV2Response mockResponse = ListObjectsV2Response.builder()
                .contents(s3Objects)
                .build();

        when(mockS3Client.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(mockResponse);

        List<String> result = lister.getAllObjects();
        assertTrue(result.contains("path1"));
        assertTrue(result.contains("path2"));
        assertEquals(2, result.size());
    }

    @Test
    public void testGetAllObjects_DuplicateBlobIds() {
        List<S3Object> s3Objects = Arrays.asList(
                S3Object.builder().key("path1/blob1").build(),
                S3Object.builder().key("path1/blob1").build(),
                S3Object.builder().key("path1/blob2").build()
        );

        ListObjectsV2Response mockResponse = ListObjectsV2Response.builder()
                .contents(s3Objects)
                .build();

        when(mockS3Client.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(mockResponse);

        List<String> result = lister.getAllObjects();
        assertEquals(List.of("path1"), result);
        assertEquals(1, result.size());
    }
}