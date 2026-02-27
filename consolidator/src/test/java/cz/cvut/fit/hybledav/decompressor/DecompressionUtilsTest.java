package cz.cvut.fit.hybledav.decompressor;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import static cz.cvut.fit.hybledav.decompressor.CompressionUtils.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DecompressionUtilsTest {
    private static final String ORIGINAL_TEXT = "Hello, compression!";

    @Test
    void testGzipDecompression() throws Exception {
        byte[] compressedData1 = compressGzip("Hello, ");
        byte[] compressedData2 = compressGzip("compression!");
        byte[] appendedData = appendBuffers(compressedData1, compressedData2);

        DecompressionUtils.GzipDecompress gzipDecompressor = new DecompressionUtils.GzipDecompress();
        String result = gzipDecompressor.decompress(new ByteArrayInputStream(appendedData));
        assertEquals(ORIGINAL_TEXT, result);
    }

    @Test
    void testXZDecompression() throws Exception {
        byte[] compressedData1 = compressXZ("Hello, ");
        byte[] compressedData2 = compressXZ("compression!");
        byte[] appendedData = appendBuffers(compressedData1, compressedData2);

        DecompressionUtils.XZDecompressor xzDecompressor = new DecompressionUtils.XZDecompressor();
        String result = xzDecompressor.decompress(new ByteArrayInputStream(appendedData));
        assertEquals(ORIGINAL_TEXT, result);
    }

    @Test
    void testZstdDecompression() throws Exception {
        byte[] compressedData1 = compressZstd("Hello, ");
        byte[] compressedData2 = compressZstd("compression!");
        byte[] appendedData = appendBuffers(compressedData1, compressedData2);

        DecompressionUtils.ZstdDecompress zstdDecompressor = new DecompressionUtils.ZstdDecompress();
        String result = zstdDecompressor.decompress(new ByteArrayInputStream(appendedData));
        assertEquals(ORIGINAL_TEXT, result);
    }

    private byte[] appendBuffers(byte[] buf1, byte[] buf2) throws Exception {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        outputStream.write(buf1);
        outputStream.write(buf2);
        return outputStream.toByteArray();
    }
}
