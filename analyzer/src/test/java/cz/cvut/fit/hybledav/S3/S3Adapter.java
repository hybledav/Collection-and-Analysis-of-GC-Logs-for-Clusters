package cz.cvut.fit.hybledav.S3;

import static cz.cvut.fit.hybledav.utils.Helper.*;

import java.net.URI;
import java.util.*;

import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public class S3Adapter implements StorageAdapter {
  private static final Logger log = LoggerFactory.getLogger(S3Adapter.class);
  @Getter
  private final S3Client client;
  @Getter
  private final S3Presigner presigner;
  @Getter
  private final String bucket;

  public S3Adapter(String endpoint, String accessKey, String secretKey, String bucket) {
    Region region = Region.of("us-east-1");
    this.bucket = bucket;
    S3Configuration s3Config = S3Configuration.builder()
            .checksumValidationEnabled(false)
            .build();
    URI uri = URI.create(endpoint);
    StaticCredentialsProvider staticCredentialsProvider = StaticCredentialsProvider.create(
            AwsBasicCredentials.create(accessKey, secretKey));
    client = S3Client.builder()
            .serviceConfiguration(s3Config)
            .endpointOverride(uri)
            .region(region)
            .credentialsProvider(staticCredentialsProvider)
            .forcePathStyle(true)
            .build();
    presigner = S3Presigner.builder()
            .serviceConfiguration(S3Configuration.builder()
                    .pathStyleAccessEnabled(true)
                    .build())
            .endpointOverride(uri)
            .region(region)
            .credentialsProvider(staticCredentialsProvider)
            .build();
  }

  @Override
  public Collection<S3Object> getItems(String prefix) {
    List<S3Object> result = new ArrayList<>();
    ListObjectsV2Request listObjectsV2Request = ListObjectsV2Request.builder()
            .bucket(bucket)
            .prefix(prefix)
            .build();

    ListObjectsV2Response listObjectsV2Response;
    do {
      listObjectsV2Response = client.listObjectsV2(listObjectsV2Request);
      result.addAll(listObjectsV2Response.contents());

      for (S3Object s3Object : listObjectsV2Response.contents()) {
        log.info("Key: {} | Size: {}", s3Object.key(), s3Object.size());
      }

      String nextContinuationToken = listObjectsV2Response.nextContinuationToken();
      listObjectsV2Request = listObjectsV2Request.toBuilder().continuationToken(nextContinuationToken).build();
    } while (listObjectsV2Response.isTruncated() != null && listObjectsV2Response.isTruncated());

    return result;
  }

  @Override
  public Optional<String> getBlob(String blobPath) {
    try {
      GetObjectRequest getObjectRequest = GetObjectRequest.builder()
              .bucket(bucket)
              .key(blobPath)
              .build();

      return Optional.of(streamToString(client.getObject(getObjectRequest)));
    } catch (Exception e) {
      log.error(e.getMessage());
    }
    return Optional.empty();
  }

  @Override
  public boolean put(String blobPath, String content) {
    try {
      PutObjectRequest putObjectRequest = PutObjectRequest.builder()
              .bucket(bucket)
              .key(blobPath)
              .contentType("application/octet-stream")
              .build();

      client.putObject(putObjectRequest,  RequestBody.fromString(content));

      log.info("Upload succeeded for: {}", blobPath);
      return true;

    } catch (S3Exception e) {
      log.error("S3 error: {}", e.awsErrorDetails().errorMessage(), e);
    } catch (Exception e) {
      log.error("Upload failed: {}", e.getMessage(), e);
    }

    return false;
  }

  @Override
  public Map<String, Map<String, Map<String, Set<String>>>> dumpItems() {
    List<S3Object> items = getItems("").stream().toList();

    Map<String, Map<String, Map<String, Set<String>>>> result = new HashMap<>();

    for (S3Object item : items) {
      String[] pathParts = item.key().split("/");
      if (pathParts.length < 3) {
        log.error("Undefined blob path structure: {}", item.key());
        continue;
      }

      String namespace = pathParts[0];
      String podId = pathParts[1];
      String containerId = pathParts[2];
      String runId = pathParts[3];

      result.computeIfAbsent(namespace, k -> new HashMap<>()).computeIfAbsent(podId, k -> new HashMap<>()).computeIfAbsent(containerId, k -> new HashSet<>());
      result.get(namespace).get(podId).get(containerId).add(runId);
    }

    return result;
  }
}
