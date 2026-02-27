package cz.cvut.fit.hybledav.lister;

import com.amazonaws.services.lambda.runtime.Context;
import cz.cvut.fit.hybledav.Blob;
import software.amazon.awssdk.services.s3.S3Client;
import com.amazonaws.services.lambda.runtime.RequestHandler;

import java.util.*;

import static cz.cvut.fit.hybledav.Helper.getItemsWithPrefix;

/**
 * AWS Lambda function handler for listing objects in an S3 bucket.
 */
public class Lister implements RequestHandler<ListerInput, List<String>> {
    static S3Client client;
    private String bucket;

    /**
     * Handles the AWS Lambda request to list logs in an S3 bucket.
     *
     * @param listerInput the input parameters for the listing
     * @param context the AWS Lambda context
     * @return a list of strings representing the paths of logs in the S3 bucket
     */
    @Override
    public List<String> handleRequest(ListerInput listerInput, Context context) {
        client = S3Client.builder().build();
        this.bucket = listerInput.getBucketName();
        return getAllObjects();
    }

    /**
     * Retrieves all logs from the S3 bucket
     *
     * @return a list of strings representing the paths of logs in the S3 bucket
     */
    List<String> getAllObjects() {
        List<Blob> items = getItemsWithPrefix("", bucket, client).values().stream().toList();

        Set<String> result = new HashSet<>();

        for (Blob item : items) {
            String[] pathParts = item.key().split("/");
            if (pathParts.length < 2) {
                continue;
            }

            String pathWithoutRunId = String.join("/", Arrays.copyOf(pathParts, pathParts.length - 1));
            result.add(pathWithoutRunId);
        }

        return result.stream().toList();
    }
}