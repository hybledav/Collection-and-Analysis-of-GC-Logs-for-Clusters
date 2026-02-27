package cz.cvut.fit.hybledav.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.cvut.fit.hybledav.config.JifaConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Service class for uploading files to Eclipse Jifa.
 */
@Service
public class JifaUploader {
    @Autowired
    JifaConfig jifaConfig;

    private static final Logger logger = LoggerFactory.getLogger(JifaUploader.class);

    HttpClient client = HttpClient.newHttpClient();

    Map<String, Object> bodyTemplate = new HashMap<>() {{
        put("filename", "");
        put("method", "URL");
        put("ossAccessKeyId", "");
        put("ossBucketName", "");
        put("ossEndpoint", "");
        put("ossObjectKey", "");
        put("ossSecretAccessKey", "");
        put("s3AccessKey", "");
        put("s3BucketName", "");
        put("s3ObjectKey", "");
        put("s3Region", "");
        put("s3SecretKey", "");
        put("scpHostname", "");
        put("scpPassword", "");
        put("scpSourcePath", "");
        put("scpUser", "");
        put("text", "");
        put("type", "GC_LOG");
    }};

    private final Duration jifaTimeout = Duration.ofSeconds(30);

    /**
     * Transfers the file to Jifa.
     *
     * @param body the request body containing file details
     * @return the transfer ID
     */
    Integer transfer(Map<String, Object> body) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(jifaConfig.getBackendUrl() + "/jifa-api/files/transfer"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(new ObjectMapper().writeValueAsString(body)))
                    .build();
            HttpResponse<String> transferIdResponse = client.send(request, HttpResponse.BodyHandlers.ofString());
            logger.info("transferIdResponse from Jifa: {}", transferIdResponse.body());
            return Integer.valueOf(transferIdResponse.body());
        } catch (InterruptedException | IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Transfer failed, make sure Jifa is running and it's exposed to analysts and the analyzer", e);
        }
    }

    /**
     * Checks the status of the file transfer.
     *
     * @param transferId the transfer ID
     * @return the file ID if the transfer is successful
     */
    Integer checkTransferStatus(Integer transferId) {
        try {
            String transferState;
            HttpResponse<String> transferStateResponse;
            Instant start = Instant.now();
            do {
                if (Instant.now().isAfter(start.plus(jifaTimeout))) {
                    logger.error("Jifa transfer took too long.");
                    throw new RuntimeException("Jifa transfer took too long.");
                }
                HttpRequest stateRequest = HttpRequest.newBuilder()
                        .uri(URI.create(jifaConfig.getBackendUrl() + "/jifa-api/files/transfer/" + transferId))
                        .GET()
                        .build();
                transferStateResponse = client.send(stateRequest, HttpResponse.BodyHandlers.ofString());
                logger.info("transferStateResponse from Jifa: {}", transferStateResponse.body());
                transferState = new ObjectMapper().readTree(transferStateResponse.body()).get("state").asText();
                Thread.sleep(1000);
            } while (!"SUCCESS".equals(transferState));
            return new ObjectMapper().readTree(transferStateResponse.body()).get("fileId").asInt();
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Retrieves the unique name of the file.
     *
     * @param fileId the file ID
     * @return the unique name of the file
     */
    String retrieveUniqueName(Integer fileId) {
        try {
            HttpRequest uniqueNameRequest = HttpRequest.newBuilder()
                .uri(URI.create(jifaConfig.getBackendUrl() + "/jifa-api/files/" + fileId))
                .header("Content-Type", "application/json")
                .GET()
                .build();
            HttpResponse<String> uniqueNameResponse = client.send(uniqueNameRequest, HttpResponse.BodyHandlers.ofString());
            return new ObjectMapper().readTree(uniqueNameResponse.body()).get("uniqueName").asText();
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Uploads a file to Jifa using the given URL.
     *
     * @param url the URL of the file to upload
     * @return the URL of the uploaded file in Jifa
     */
    public String upload(URL url) {
        Map<String, Object> body = new HashMap<>(bodyTemplate);
        body.put("url", url.toString());
        Integer transferId = transfer(body);
        logger.info("TransferId: {}", transferId);
        Integer fileId = checkTransferStatus(transferId);
        logger.info("FieldId: {}", fileId);
        String uniqueName = retrieveUniqueName(fileId);
        logger.info("uniqueName: {}", uniqueName);
        return jifaConfig.getFrontendUrl() + "/gc-log-analysis/" + uniqueName;
    }

    /**
     * Checks if Jifa is configured.
     *
     * @return true if Jifa is configured
     */
    public boolean isConfigured() {
        return jifaConfig.getBackendUrl() != null && !jifaConfig.getBackendUrl().isEmpty() &&
                jifaConfig.getFrontendUrl() != null && !jifaConfig.getFrontendUrl().isEmpty();
    }
}