package cz.cvut.fit.hybledav.timeline;

/**
 * Class representing the input parameters for the Timeline.
 */
public class TimelineInput {
    private String bucketName;
    private String prefix;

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
}