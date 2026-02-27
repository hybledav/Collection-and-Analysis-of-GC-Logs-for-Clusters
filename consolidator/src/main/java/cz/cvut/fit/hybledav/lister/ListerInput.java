package cz.cvut.fit.hybledav.lister;

/**
 * Class representing the input parameters for the Lister.
 */
public class ListerInput {
    private String bucketName;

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
}