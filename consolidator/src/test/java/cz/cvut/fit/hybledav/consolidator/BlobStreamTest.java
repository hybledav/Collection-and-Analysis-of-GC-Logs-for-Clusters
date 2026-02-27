package cz.cvut.fit.hybledav.consolidator;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cz.cvut.fit.hybledav.Blob;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

class BlobSequenceStreamTest {

    private S3Client mockClient;
    private Blob mockBlob1;
    private Blob mockBlob2;
    private BlobSequenceStream blobSequenceStream;

    @BeforeEach
    void setUp() {
        mockClient = mock(S3Client.class);
        mockBlob1 = mock(Blob.class);
        mockBlob2 = mock(Blob.class);
        List<Blob> blobs = Arrays.asList(mockBlob1, mockBlob2);
        blobSequenceStream = new BlobSequenceStream(mockClient, "bucketName", blobs);
    }

    @Test
    void readSingleByteFromSingleBlob() throws IOException {
        byte[] data = {1, 2, 3};
        InputStream inputStream = new ByteArrayInputStream(data);
        when(mockBlob1.getStream(anyString(), any(S3Client.class))).thenReturn(inputStream);

        assertEquals(1, blobSequenceStream.read());
        assertEquals(2, blobSequenceStream.read());
        assertEquals(3, blobSequenceStream.read());
        assertEquals(-1, blobSequenceStream.read());
    }

    @Test
    void readMultipleBytesFromMultipleBlobs() throws IOException {
        byte[] data1 = {1, 2};
        byte[] data2 = {3, 4};
        InputStream inputStream1 = new ByteArrayInputStream(data1);
        InputStream inputStream2 = new ByteArrayInputStream(data2);
        when(mockBlob1.getStream(anyString(), any(S3Client.class))).thenReturn(inputStream1);
        when(mockBlob2.getStream(anyString(), any(S3Client.class))).thenReturn(inputStream2);

        byte[] buffer = new byte[4];
        int bytesRead = blobSequenceStream.read(buffer, 0, 4);

        assertEquals(4, bytesRead);
        assertArrayEquals(new byte[]{1, 2, 3, 4}, buffer);
    }

    @Test
    void readWithNullBufferThrowsException() {
        assertThrows(NullPointerException.class, () -> blobSequenceStream.read(null, 0, 1));
    }

    @Test
    void readWithInvalidOffsetOrLengthThrowsException() {
        byte[] buffer = new byte[4];
        assertThrows(IndexOutOfBoundsException.class, () -> blobSequenceStream.read(buffer, -1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> blobSequenceStream.read(buffer, 0, 5));
    }

    @Test
    void readWithZeroLengthReturnsZero() throws IOException {
        byte[] buffer = new byte[4];
        assertEquals(0, blobSequenceStream.read(buffer, 0, 0));
    }

    @Test
    void closeClosesCurrentStream() throws IOException {
        InputStream inputStream = mock(InputStream.class);
        when(mockBlob1.getStream(anyString(), any(S3Client.class))).thenReturn(inputStream);

        blobSequenceStream.read();
        blobSequenceStream.close();

        verify(inputStream).close();
    }
}
