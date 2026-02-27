package cz.cvut.fit.hybledav.decompressor;

import com.github.luben.zstd.ZstdInputStream;
import org.tukaani.xz.XZInputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

/**
 * Utility class for decompressing data.
 */
public class DecompressionUtils {

    /**
     * Decompresses the given byte array using the specified compression algorithm.
     *
     * @param buffer the byte array to be decompressed
     * @param bytesRead the number of bytes read from the buffer
     * @param compression the compression algorithm to be used (e.g., "gzip", "xz", "zstd")
     * @return the decompressed data as a byte array
     * @throws RuntimeException if the compression algorithm is unknown or decompression fails
     */
    public static byte[] decompress(byte[] buffer, int bytesRead, String compression) {
        Decompressor decompressor = switch (compression) {
            case "gzip" -> new DecompressionUtils.GzipDecompress();
            case "xz" -> new DecompressionUtils.XZDecompressor();
            case "zstd" -> new DecompressionUtils.ZstdDecompress();
            default -> throw new RuntimeException("Unknown compression");
        };
        try {
            return decompressor.decompress(new ByteArrayInputStream(buffer, 0, bytesRead)).getBytes();
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Decompression failed");
        }
    }

    /**
     * Interface for decompression strategies.
     */
    interface Decompressor {
        /**
         * Decompresses the data from the given input stream.
         *
         * @param bis the input stream containing the compressed data
         * @return the decompressed data as a string
         * @throws IOException if an I/O error occurs during decompression
         */
        String decompress(InputStream bis) throws IOException;
    }

    /**
     * Gzip decompression strategy.
     */
    static class GzipDecompress implements Decompressor {
        /**
         * Decompresses the data from the given GZIP input stream.
         *
         * @param bis the input stream containing the compressed data
         * @return the decompressed data as a string
         * @throws IOException if an I/O error occurs during decompression
         */
        public String decompress(InputStream bis) throws IOException {
            try (GZIPInputStream gzipIS = new GZIPInputStream(bis);
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {

                byte[] buffer = new byte[1024];
                int bytesRead;

                while ((bytesRead = gzipIS.read(buffer)) != -1) {
                    bos.write(buffer, 0, bytesRead);
                }

                return bos.toString(StandardCharsets.UTF_8);
            }
        }
    }

    /**
     * XZ decompression strategy.
     */
    static class XZDecompressor implements Decompressor {
        /**
         * Decompresses the data from the given XZ input stream.
         *
         * @param bis the input stream containing the compressed data
         * @return the decompressed data as a string
         * @throws IOException if an I/O error occurs during decompression
         */
        public String decompress(InputStream bis) throws IOException {
            try (XZInputStream xzIS = new XZInputStream(bis);
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {

                byte[] buffer = new byte[1024];
                int bytesRead;

                while ((bytesRead = xzIS.read(buffer)) != -1) {
                    bos.write(buffer, 0, bytesRead);
                }

                return bos.toString(StandardCharsets.UTF_8);
            }
        }
    }

    /**
     * Zstd decompression strategy.
     */
    static class ZstdDecompress implements Decompressor {
        /**
         * Decompresses the data from the given Zstd input stream.
         *
         * @param bis the input stream containing the compressed data
         * @return the decompressed data as a string
         * @throws IOException if an I/O error occurs during decompression
         */
        public String decompress(InputStream bis) throws IOException {
            try (ZstdInputStream zstdIS = new ZstdInputStream(bis);
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {

                byte[] buffer = new byte[1024];
                int bytesRead;

                while ((bytesRead = zstdIS.read(buffer)) != -1) {
                    bos.write(buffer, 0, bytesRead);
                }

                return bos.toString(StandardCharsets.UTF_8);
            }
        }
    }
}