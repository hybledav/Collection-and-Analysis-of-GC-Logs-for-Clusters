package cz.cvut.fit.hybledav.consolidator;

import java.time.Instant;

/**
 * Class representing the input parameters for the Consolidator.
 */
public class ConsolidatorInput {
    private String bucketName;
    private String prefix;
    private long fromTimestamp;
    private long toTimestamp;
    private Boolean outputCompression;

    /**
     * Gets the name of the S3 bucket.
     *
     * @return the name of the S3 bucket
     */
    public String getBucketName() {
        return bucketName;
    }

    /**
     * Sets the name of the S3 bucket.
     *
     * @param bucketName the name of the S3 bucket
     */
    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    /**
     * Gets the from timestamp as an Instant.
     *
     * @return the from timestamp as an Instant
     */
    public Instant getFromTimestampInstant() {
        return Instant.ofEpochMilli(fromTimestamp);
    }

    /**
     * Gets the from timestamp in milliseconds.
     *
     * @return the from timestamp in milliseconds
     */
    public long getFromTimestamp() {
        return fromTimestamp;
    }

    /**
     * Sets the from timestamp in milliseconds.
     *
     * @param fromTimestamp the from timestamp in milliseconds
     */
    public void setFromTimestamp(long fromTimestamp) {
        this.fromTimestamp = fromTimestamp;
    }

    /**
     * Gets the to timestamp in milliseconds.
     *
     * @return the to timestamp in milliseconds
     */
    public long getToTimestamp() {
        return toTimestamp;
    }

    /**
     * Gets the to timestamp as an Instant.
     *
     * @return the to timestamp as an Instant
     */
    public Instant getToTimestampInstant() {
        return Instant.ofEpochMilli(toTimestamp);
    }

    /**
     * Sets the to timestamp in milliseconds.
     *
     * @param toTimestamp the to timestamp in milliseconds
     */
    public void setToTimestamp(long toTimestamp) {
        this.toTimestamp = toTimestamp;
    }

    /**
     * Gets the prefix for the S3 objects.
     *
     * @return the prefix for the S3 objects
     */
    public String getPrefix() {
        return prefix;
    }

    /**
     * Sets the prefix for the S3 objects.
     *
     * @param prefix the prefix for the S3 objects
     */
    public void setPrefix(String prefix) {
        this.prefix = prefix;
    }

    /**
     * Gets the output compression flag.
     *
     * @return the output compression flag
     */
    public Boolean getOutputCompression() {
        return outputCompression;
    }

    /**
     * Sets the output compression flag.
     *
     * @param outputCompression the output compression flag
     */
    public void setOutputCompression(Boolean outputCompression) {
        this.outputCompression = outputCompression;
    }
}