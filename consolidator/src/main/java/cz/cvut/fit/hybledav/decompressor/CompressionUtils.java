package cz.cvut.fit.hybledav.decompressor;

import com.github.luben.zstd.ZstdOutputStream;
import org.tukaani.xz.XZOutputStream;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;

/**
 * Utility class for compressing data.
 */
public class CompressionUtils {

    /**
     * Compresses the given data using GZIP compression.
     *
     * @param data the data to be compressed
     * @return the compressed data as a byte array
     * @throws Exception if an I/O error occurs during compression
     */
    public static byte[] compressGzip(String data) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (GZIPOutputStream gzipOS = new GZIPOutputStream(bos)) {
            gzipOS.write(data.getBytes(StandardCharsets.UTF_8));
        }
        return bos.toByteArray();
    }

    /**
     * Compresses the given data using XZ compression.
     *
     * @param data the data to be compressed
     * @return the compressed data as a byte array
     * @throws Exception if an I/O error occurs during compression
     */
    public static byte[] compressXZ(String data) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (XZOutputStream xzOS = new XZOutputStream(bos, new org.tukaani.xz.LZMA2Options())) {
            xzOS.write(data.getBytes(StandardCharsets.UTF_8));
        }
        return bos.toByteArray();
    }

    /**
     * Compresses the given data using Zstd compression.
     *
     * @param data the data to be compressed
     * @return the compressed data as a byte array
     * @throws Exception if an I/O error occurs during compression
     */
    public static byte[] compressZstd(String data) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZstdOutputStream zstdOS = new ZstdOutputStream(bos)) {
            zstdOS.write(data.getBytes(StandardCharsets.UTF_8));
        }
        return bos.toByteArray();
    }
}