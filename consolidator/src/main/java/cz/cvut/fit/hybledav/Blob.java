package cz.cvut.fit.hybledav;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.InputStream;
import java.time.Instant;

import static cz.cvut.fit.hybledav.Helper.getBlob;

/**
 * Class representing a blob object in an S3 bucket.
 */
public class Blob {
    private final String key;
    private Instant timestamp;
    private final Long size;

    /**
     * Constructs a Blob object from an S3Object.
     *
     * @param s3Object the S3Object to construct the Blob from
     */
    public Blob(S3Object s3Object) {
        this(s3Object.key(), s3Object.lastModified(), s3Object.size());
    }

    /**
     * Constructs a Blob object with the specified key, timestamp, and size.
     *
     * @param key the key of the blob
     * @param timestamp the timestamp of the blob
     * @param size the size of the blob
     */
    public Blob(String key, Instant timestamp, Long size) {
        this.key = key;
        this.timestamp = timestamp;
        this.size = size;
    }

    /**
     * Gets the key of the blob.
     *
     * @return the key of the blob
     */
    public String key() {
        return key;
    }

    /**
     * Gets the size of the blob.
     *
     * @return the size of the blob
     */
    public Long size() {
        return size;
    }

    /**
     * Gets the timestamp of the blob.
     *
     * @return the timestamp of the blob
     */
    public Instant timestamp() {
        return timestamp;
    }

    /**
     * Sets the timestamp of the blob.
     *
     * @param timestamp the new timestamp of the blob
     */
    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Gets the content of the blob as a string.
     *
     * @param bucketName the name of the S3 bucket
     * @param client the S3 client to use
     * @return the content of the blob as a string
     */
    public String getContent(String bucketName, S3Client client) {
        return getBlob(key, bucketName, client);
    }

    /**
     * Gets the content of the blob as an InputStream.
     *
     * @param bucket the name of the S3 bucket
     * @param client the S3 client to use
     * @return the content of the blob as an InputStream
     */
    public InputStream getStream(String bucket, S3Client client) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        return client.getObject(getObjectRequest);
    }
}