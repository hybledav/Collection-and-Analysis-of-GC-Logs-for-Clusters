package cz.cvut.fit.hybledav;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.time.Instant;
import java.util.*;

/**
 * Helper class containing utility methods for S3 operations and data processing.
 */
public class Helper {

    /**
     * Retrieves a LogDir object containing information about logs in an S3 bucket.
     *
     * @param prefix the prefix for the S3 objects
     * @param bucket the name of the S3 bucket
     * @param client the S3 client to use
     * @return a LogDir object containing log information
     */
    public static LogDir getLogDir(String prefix, String bucket, S3Client client) {
        Map<String, Blob> blobs = getBlobsWithPrefix(
                prefix + "/",
                bucket,
                client
        );
        System.out.println("Retrieved " + blobs.size() + " items with prefix " + blobs);
        Map<String, Blob> chunkMap = new HashMap<>();
        List<Blob> accumulators = new ArrayList<>();
        Map<String, Instant> overrideMap = null;
        Long startTime = null;
        String compression = null;

        for (Blob blob : blobs.values()) {
            if (blob.key().contains("accumulator")) {
                accumulators.add(blob);
            } else if (blob.key().contains("override")) {
                String overrideJson = getBlob(blob.key(), bucket, client);
                overrideMap = parseTimelineOverride(overrideJson);
            } else if (blob.key().contains("start_time")) {
                String stringStartTime = getBlob(blob.key(), bucket, client).trim();
                startTime = Instant.ofEpochSecond(Long.parseLong(stringStartTime)).toEpochMilli();
            } else {
                chunkMap.put(blob.key(), blob);
                if (compression == null) {
                    String contentEncoding = getContentEncoding(blob.key(), client, bucket);
                    compression = contentEncoding == null ? "none" : contentEncoding;
                    System.out.println("Compression set to " + compression);
                }
            }
        }

        if (overrideMap != null) {
            overrideMap.forEach((blobname, instant) -> {
                System.out.println("Setting timestamp for " + prefix + "/" + blobname + " to " + instant);
                if (chunkMap.containsKey(prefix + "/" + blobname)) {
                    chunkMap.get(prefix + "/" + blobname).setTimestamp(instant);
                } else {
                    throw new RuntimeException("Couldn't find blob " + blobname);
                }
            });
        }

        return new LogDir(startTime, chunkMap, accumulators, compression);
    }

    /**
     * Retrieves a map of Blob objects with a specified prefix from an S3 bucket.
     *
     * @param prefix the prefix for the S3 objects
     * @param bucket the name of the S3 bucket
     * @param client the S3 client to use
     * @return a map of Blob objects
     */
    public static Map<String, Blob> getBlobsWithPrefix(String prefix, String bucket, S3Client client) {
        Map<String, Blob> blobs = getItemsWithPrefix(prefix, bucket, client);
        blobs.values().removeIf(blob -> blob.key().endsWith("/") && blob.size().equals(0L));
        return blobs;
    }

    /**
     * Retrieves a map of items with a specified prefix from an S3 bucket.
     *
     * @param prefix the prefix for the S3 objects
     * @param bucket the name of the S3 bucket
     * @param client the S3 client to use
     * @return a map of items
     */
    public static Map<String, Blob> getItemsWithPrefix(String prefix, String bucket, S3Client client) {
        Map<String, Blob> items = new HashMap<>();
        ListObjectsV2Request listObjectsV2Request = ListObjectsV2Request.builder()
                .bucket(bucket)
                .prefix(prefix)
                .build();

        ListObjectsV2Response listObjectsV2Response;
        do {
            listObjectsV2Response = client.listObjectsV2(listObjectsV2Request);
            List<Blob> responses = listObjectsV2Response.contents().stream().map(Blob::new).toList();
            responses.forEach(blob -> items.put(blob.key(), blob));

            String nextContinuationToken = listObjectsV2Response.nextContinuationToken();
            listObjectsV2Request = listObjectsV2Request.toBuilder().continuationToken(nextContinuationToken).build();
        } while (listObjectsV2Response.isTruncated() != null && listObjectsV2Response.isTruncated());
        return items;
    }

    /**
     * Retrieves the content encoding of an S3 object.
     *
     * @param blobPath the path of the S3 object
     * @param s3 the S3 client to use
     * @param bucketName the name of the S3 bucket
     * @return the content encoding of the S3 object
     */
    private static String getContentEncoding(String blobPath, S3Client s3, String bucketName) {
        HeadObjectRequest headRequest = HeadObjectRequest.builder()
                .bucket(bucketName)
                .key(blobPath)
                .build();

        HeadObjectResponse headResponse = s3.headObject(headRequest);
        return headResponse.contentEncoding();
    }

    /**
     * Parses a JSON string to retrieve a map of timeline overrides.
     *
     * @param json the JSON string to parse
     * @return a map of timeline overrides
     */
    public static Map<String, Instant> parseTimelineOverride(String json) {
        ObjectMapper mapper = new ObjectMapper();
        TypeReference<HashMap<String, Long>> typeRef = new TypeReference<HashMap<String, Long>>() {};
        try {
            Map<String, Instant> result = new HashMap<>();
            mapper.readValue(json, typeRef).forEach((s, aLong) -> {
                result.put(s, Instant.ofEpochSecond(aLong));
            });
            return result;
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Converts an InputStream to a String.
     *
     * @param inputStream the InputStream to convert
     * @return the content of the InputStream as a String
     * @throws IOException if an I/O error occurs
     */
    public static String streamToString(InputStream inputStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        StringBuilder content = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            content.append(line).append(System.lineSeparator());
        }
        return content.toString();
    }

    /**
     * Retrieves the content of an S3 object as a String.
     *
     * @param blobPath the path of the S3 object
     * @param bucket the name of the S3 bucket
     * @param client the S3 client to use
     * @return the content of the S3 object as a String
     */
    public static String getBlob(String blobPath, String bucket, S3Client client) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(blobPath)
                .build();

        try {
            return streamToString(client.getObject(getObjectRequest));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}