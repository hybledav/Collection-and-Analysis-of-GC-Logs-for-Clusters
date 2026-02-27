package cz.cvut.fit.hybledav.consolidator;

import cz.cvut.fit.hybledav.Blob;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * InputStream implementation for reading data from a list of Blob objects stored in an S3 bucket.
 */
public class BlobSequenceStream extends InputStream {
    private final S3Client client;
    private final String bucketName;
    private final List<Blob> blobs;
    private InputStream currentStream;
    private int currentBlobIndex;

    /**
     * Constructs a BlobSequenceStream with the specified S3 client, bucket name, and list of blobs.
     *
     * @param client the S3 client used to access the blobs
     * @param bucketName the name of the S3 bucket containing the blobs
     * @param blobs the list of Blob objects to be read
     */
    public BlobSequenceStream(S3Client client, String bucketName, List<Blob> blobs) {
        this.client = client;
        this.bucketName = bucketName;
        this.blobs = blobs;
        this.currentBlobIndex = 0;
        this.currentStream = null;
    }

    /**
     * Reads a single byte of data from the input stream.
     *
     * @return the byte read, or -1 if the end of the stream is reached
     * @throws IOException if an I/O error occurs
     */
    @Override
    public int read() throws IOException {
        byte[] singleByte = new byte[1];
        int bytesRead = read(singleByte, 0, 1);
        return bytesRead == -1 ? -1 : singleByte[0] & 0xFF;
    }

    /**
     * Reads up to len bytes of data from the input stream into an array of bytes.
     *
     * @param b the buffer into which the data is read
     * @param off the start offset in the array b at which the data is written
     * @param len the maximum number of bytes to read
     * @return the total number of bytes read, or -1 if the end of the stream is reached
     * @throws IOException if an I/O error occurs
     */
    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        if (b == null) {
            throw new NullPointerException();
        }
        if (off < 0 || len < 0 || len > b.length - off) {
            throw new IndexOutOfBoundsException("Invalid offset or length");
        }
        if (len == 0) {
            return 0;
        }

        int totalBytesRead = 0;

        while (currentBlobIndex < blobs.size()) {
            if (currentStream == null) {
                openNextBlob();
                if (currentStream == null) {
                    break;
                }
            }

            int bytesRead = currentStream.read(b, off + totalBytesRead, len - totalBytesRead);
            if (bytesRead == -1) {
                currentStream.close();
                currentStream = null;
                currentBlobIndex++;
            } else {
                totalBytesRead += bytesRead;
                if (totalBytesRead == len) {
                    return totalBytesRead;
                }
            }
        }

        return totalBytesRead == 0 ? -1 : totalBytesRead;
    }

    /**
     * Opens the next blob in the list and initializes the currentStream.
     */
    private void openNextBlob() {
        if (currentBlobIndex < blobs.size()) {
            Blob blob = blobs.get(currentBlobIndex);
            InputStream rawStream = blob.getStream(bucketName, client);
            if (rawStream != null) {
                currentStream = new BufferedInputStream(rawStream);
            }
        }
    }

    /**
     * Closes the current stream and releases any system resources associated with it.
     *
     * @throws IOException if an I/O error occurs
     */
    @Override
    public void close() throws IOException {
        if (currentStream != null) {
            currentStream.close();
            currentStream = null;
        }
        currentBlobIndex = blobs.size();
    }
}