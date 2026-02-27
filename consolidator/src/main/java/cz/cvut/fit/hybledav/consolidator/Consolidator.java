package cz.cvut.fit.hybledav.consolidator;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import cz.cvut.fit.hybledav.Blob;
import cz.cvut.fit.hybledav.LogDir;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.core.retry.backoff.BackoffStrategy;
import software.amazon.awssdk.core.retry.conditions.RetryCondition;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.io.*;
import java.net.URL;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static cz.cvut.fit.hybledav.Helper.*;
import static cz.cvut.fit.hybledav.decompressor.DecompressionUtils.decompress;

/**
 * AWS Lambda function handler for consolidating log chunks stored in S3.
 */
public class Consolidator implements RequestHandler<ConsolidatorInput, URL> {
    private final static Integer BUFFER_SIZE = 78 * 1024 * 1024;
    public final static String ACCUMULATOR_PREFIX = "accumulator";
    static S3Client client;
    static S3Presigner presigner;

    /**
     * Handles the AWS Lambda request to consolidate log chunks.
     *
     * @param consolidatorInput the input parameters for the consolidation
     * @param context the AWS Lambda context
     * @return the presigned URL for accessing the consolidated log file
     */
    @Override
    public URL handleRequest(ConsolidatorInput consolidatorInput, Context context) {
        RetryPolicy retryPolicy = RetryPolicy.builder()
                .retryCondition(RetryCondition.defaultRetryCondition())
                .backoffStrategy(BackoffStrategy.defaultStrategy())
                .numRetries(3)
                .build();
        client = S3Client.builder()
                .overrideConfiguration(ClientOverrideConfiguration.builder()
                        .retryPolicy(retryPolicy)
                        .build())
                .build();
        presigner = S3Presigner.builder().build();
        return consolidate(consolidatorInput);
    }

    /**
     * Sets the S3 client.
     *
     * @param client the S3 client to be used
     */
    public void setClient(S3Client client) {
        Consolidator.client = client;
    }

    /**
     * Sets the S3 presigner.
     *
     * @param presigner the S3 presigner to be used
     */
    public void setPresigner(S3Presigner presigner) {
        Consolidator.presigner = presigner;
    }

    /**
     * Consolidates log files based on the input parameters.
     *
     * @param consolidatorInput the input parameters for the consolidation
     * @return the presigned URL for accessing the consolidated log file
     */
    public URL consolidate(ConsolidatorInput consolidatorInput) {
        System.out.println("Consolidating " + consolidatorInput.getPrefix() + " from " + consolidatorInput.getFromTimestampInstant().toEpochMilli() + " to " + consolidatorInput.getToTimestampInstant().toEpochMilli());
        String prefix = consolidatorInput.getPrefix();
        if (consolidatorInput.getPrefix().endsWith("/")) {
            prefix = consolidatorInput.getPrefix().substring(0, consolidatorInput.getPrefix().length() - 1);
        }
        LogDir logDir = getLogDir(prefix, consolidatorInput.getBucketName(), client);

        List<Blob> interval = logDir.getChunks().values().stream()
                .filter(blob ->
                        blob.timestamp().isAfter(consolidatorInput.getFromTimestampInstant()) &&
                        blob.timestamp().isBefore(consolidatorInput.getToTimestampInstant().plusMillis(1)))
                .sorted(Comparator.comparing(Blob::timestamp))
                .toList();

        Instant fromTimestamp = interval.stream().findFirst().orElseThrow(() -> new RuntimeException("No items found")).timestamp();
        Instant toTimestamp = interval.get(interval.size() - 1).timestamp();

        String resultingAccumulator = ACCUMULATOR_PREFIX + "-" + fromTimestamp.toEpochMilli() + "-" + toTimestamp.toEpochMilli() + "-" + logDir.getCompression();

        String resultingPath;
        if (accumulatorExists(logDir, resultingAccumulator)) {
            resultingPath = prefix + "/" + resultingAccumulator;
        } else if (interval.size() == 1 && (consolidatorInput.getOutputCompression() || (!consolidatorInput.getOutputCompression() && "none".equals(logDir.getCompression())))) {
            resultingPath = interval.get(0).key();
        } else {
            resultingPath = prefix + "/" + resultingAccumulator;
            multipartUpload(consolidatorInput.getBucketName(), interval, resultingPath, client, logDir.getCompression(), consolidatorInput.getOutputCompression());
        }

        return presigner
                .presignGetObject(r -> r.signatureDuration(Duration.ofMinutes(15))
                .getObjectRequest(g -> g.bucket(consolidatorInput.getBucketName()).key(resultingPath)))
                .url();
    }

    /**
     * Checks if the accumulator already exists.
     *
     * @param logDir the log directory
     * @param resultingAccumulator the name of the resulting accumulator
     * @return true if the accumulator exists, false otherwise
     */
    private static boolean accumulatorExists(LogDir logDir, String resultingAccumulator) {
        return logDir.getAccumulators().stream().map(Blob::key).anyMatch(key -> key.equals(resultingAccumulator));
    }

    /**
     * Performs a multipart upload of the consolidated log file to S3.
     *
     * @param bucket the name of the S3 bucket
     * @param interval the list of blobs to be uploaded
     * @param resultingPath the resulting path of the uploaded blob
     * @param client the S3 client
     * @param compression the compression type
     * @param outputCompression whether the output should be compressed
     */
    public static void multipartUpload(String bucket, List<Blob> interval, String resultingPath, S3Client client, String compression, Boolean outputCompression) {
        InputStream stream = new BlobSequenceStream(client, bucket, interval);

        String contentEncoding = compression;
        if (!outputCompression && compression != null && !"none".equals(compression)) {
            contentEncoding = "none";
        }

        var multipart = initiateMultipartUpload(bucket, resultingPath, client, contentEncoding);

        String uploadId = multipart.uploadId();

        Integer partNumber = 1;
        List<CompletedPart> completedParts = new ArrayList<>();
        byte[] buffer = new byte[BUFFER_SIZE];
        try {
            int bytesRead = 0;
            while(true) {
                int currentBytesRead = stream.read(buffer, bytesRead, BUFFER_SIZE - bytesRead);
                if (currentBytesRead > 0) {
                    bytesRead += currentBytesRead;
                }
                if (bytesRead < BUFFER_SIZE && currentBytesRead != -1) {
                    continue;
                }
                if (!outputCompression && compression != null && !"none".equals(compression)) {
                    System.out.println("Decompressing part " + partNumber);
                    buffer = decompress(buffer, bytesRead, compression);
                    bytesRead = buffer.length;
                }
                System.out.println("Uploading part " + partNumber + " with " + bytesRead + " bytes");
                CompletedPart completedPart = uploadPart(bucket, resultingPath, client, uploadId, partNumber, bytesRead, buffer);
                partNumber++;
                completedParts.add(completedPart);
                if (currentBytesRead == -1) {
                    break;
                }
                bytesRead = 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            client.abortMultipartUpload(AbortMultipartUploadRequest.builder()
                    .bucket(bucket)
                    .key(resultingPath)
                    .uploadId(uploadId)
                    .build());
            throw new RuntimeException("Multipart upload failed", e);
        }

        client.completeMultipartUpload(CompleteMultipartUploadRequest.builder()
                .bucket(bucket)
                .key(resultingPath)
                .uploadId(uploadId)
                .multipartUpload(CompletedMultipartUpload.builder()
                        .parts(completedParts)
                        .build())
                .build());
    }

    /**
     * Uploads a part of the file to S3.
     *
     * @param bucket the name of the S3 bucket
     * @param resultingPath the resulting path of the uploaded file
     * @param client the S3 client
     * @param uploadId the upload ID
     * @param partNumber the part number
     * @param bytesRead the number of bytes read
     * @param buffer the buffer containing the data to be uploaded
     * @return the completed part
     */
    private static CompletedPart uploadPart(String bucket, String resultingPath, S3Client client, String uploadId, Integer partNumber, int bytesRead, byte[] buffer) {
        UploadPartRequest uploadPartRequest = getUploadPartRequest(bucket, resultingPath, uploadId, partNumber);
        RequestBody requestBody = RequestBody.fromInputStream(new ByteArrayInputStream(buffer, 0, bytesRead), bytesRead);
        String etag = client.uploadPart(uploadPartRequest, requestBody).eTag();
        return CompletedPart.builder()
                .partNumber(partNumber)
                .eTag(etag)
                .build();
    }

    /**
     * Creates an upload part request.
     *
     * @param bucket the name of the S3 bucket
     * @param resultingPath the resulting path of the uploaded file
     * @param uploadId the upload ID
     * @param partNumber the part number
     * @return the upload part request
     */
    private static UploadPartRequest getUploadPartRequest(String bucket, String resultingPath, String uploadId, Integer partNumber) {
        return UploadPartRequest.builder()
                .bucket(bucket)
                .key(resultingPath)
                .uploadId(uploadId)
                .partNumber(partNumber)
                .build();
    }

    /**
     * Initiates a multipart upload to S3.
     *
     * @param bucket the name of the S3 bucket
     * @param resultingPath the resulting path of the uploaded file
     * @param client the S3 client
     * @param compression the compression type
     * @return the response from initiating the multipart upload
     */
    private static CreateMultipartUploadResponse initiateMultipartUpload(String bucket, String resultingPath, S3Client client, String compression) {
        var multipartBuilder = CreateMultipartUploadRequest.builder()
                .bucket(bucket)
                .key(resultingPath);

        if (compression != null && !"none".equals(compression)) {
            multipartBuilder.contentEncoding(compression);
        }

        return client.createMultipartUpload(multipartBuilder.build());
    }
}