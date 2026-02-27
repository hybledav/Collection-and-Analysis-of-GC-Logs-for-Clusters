package cz.cvut.fit.hybledav.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.cvut.fit.hybledav.config.GCEasyConfig;
import cz.cvut.fit.hybledav.engine.gceasy.GCReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/**
 * Service class for interacting with the GC-Easy API.
 */
@Service
public class GCEasyService {
    @Autowired
    GCEasyConfig gcEasyConfig;

    String endpoint;

    private static final Logger logger = LoggerFactory.getLogger(GCEasyService.class);

    boolean useAPI = false;

    /**
     * Initializes the service when the application is ready.
     * initializes the endpoint URL for the GC-Easy API using the provided API key and host.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        if (gcEasyConfig.getApiKey() == null) {
            logger.error("UNABLE TO LOAD GC-EASY API KEY, following requests will be ignored");
        } else {
            useAPI = true;
            this.endpoint = gcEasyConfig.getHost() + "/analyzeGC?apiKey=" + gcEasyConfig.getApiKey();
        }
    }

    /**
     * Analyzes the given presigned URL with the specified compression.
     *
     * @param presignedUrl the presigned URL to analyze
     * @param compression the compression type used
     * @return the result of the analysis as a String
     */
    public String analyze(URL presignedUrl, String compression) {
        if (!useAPI) {
            throw new RuntimeException("GC-Easy API key is not set");
        } else {
            return makeRequest(presignedUrl, compression);
        }
    }

    /**
     * Creates an analysis report from the given response.
     *
     * @param response the response to create the report from
     * @return the created GCReport
     */
    public GCReport createReport(String response) {
        ObjectMapper objectMapper = new ObjectMapper();
        GCReport report;
        try {
            report = objectMapper.readValue(response, GCReport.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        return report;
    }

    /**
     * Makes a request to the GC-Easy API with the given presigned URL and compression.
     *
     * @param presignedUrl the presigned URL to analyze
     * @param compression the compression type used
     * @return the response from the GC-Easy API as a String
     */
    private String makeRequest(URL presignedUrl, String compression) {
        HttpURLConnection connection = null;
        StringBuilder response = new StringBuilder();
        try {
            String location = URLEncoder.encode(presignedUrl.toString(), "UTF-8");

            String requestUrl = endpoint + "&location=" + location;
            URL url = new URL(requestUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "text");

            if (compression != null && !"none".equals(compression)) {
                if ("gzip".equals(compression)) {
                    connection.setRequestProperty("Content-Encoding", "gz");
                } else if ("lzma".equals(compression)) {
                    connection.setRequestProperty("Content-Encoding", "xz");
                } else {
                    connection.setRequestProperty("Content-Encoding", compression); // xz or zstd is okay
                }
            }

            connection.setDoOutput(true);
            try (OutputStream os = connection.getOutputStream()) {
                os.write("".getBytes());
            }

            int responseCode = connection.getResponseCode();
            logger.info("Response Code: {}", responseCode);

            try (BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                String inputLine;
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        logger.info("Response from GC-EASY:{}", response);
        return response.toString();
    }

    /**
     * Checks if the service is configured to use the GC-Easy API.
     *
     * @return true if the service is configured, false otherwise
     */
    public boolean isConfigured() {
        return useAPI;
    }
}