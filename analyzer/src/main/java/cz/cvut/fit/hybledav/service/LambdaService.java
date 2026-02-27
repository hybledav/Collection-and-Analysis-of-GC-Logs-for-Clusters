package cz.cvut.fit.hybledav.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import cz.cvut.fit.hybledav.config.LambdaConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URL;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service class for interacting with AWS Lambda functions.
 */
@Service
public class LambdaService {
    LambdaConfig lambdaConfig;
    LambdaInvoker lambdaInvoker;

    /**
     * Constructs a LambdaService with the specified LambdaConfig and LambdaInvoker.
     *
     * @param lambdaConfig the configuration for AWS Lambda
     * @param lambdaInvoker the invoker for AWS Lambda functions
     */
    @Autowired
    public LambdaService(LambdaConfig lambdaConfig, LambdaInvoker lambdaInvoker) {
        this.lambdaConfig = lambdaConfig;
        this.lambdaInvoker = lambdaInvoker;
    }

    /**
     * Retrieves logs from AWS Lambda.
     *
     * @return a list containing log data
     */
    public List<String> getLogs() {
        String response = lambdaInvoker.invoke(new HashMap<>(), lambdaConfig.getListerName());
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            return objectMapper.readValue(
                    response,
                    new TypeReference<>() {}
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Retrieves info about the collected log from AWS Lambda based on the given prefix.
     *
     * @param prefix the prefix for the log
     * @return a map containing info about the log, including timeline
     */
    public Map<String, Object> timeline(String prefix) {
        Map<Object, Object> body = new HashMap<>();
        body.put("prefix", prefix);
        String response = lambdaInvoker.invoke(body, lambdaConfig.getTimelineName());
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            return objectMapper.readValue(response, new TypeReference<>() {});
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Retrieves a presigned URL for accessing logs within a specified time range.
     *
     * @param prefix the prefix for the logs
     * @param from the start time of the log range
     * @param to the end time of the log range
     * @param outputCompression whether the output should be compressed
     * @return the presigned URL for accessing the logs
     */
    public URL getPresignedUrl(String prefix, Instant from, Instant to, Boolean outputCompression) {
        HashMap<Object, Object> body = new HashMap<>();
        body.put("prefix", prefix);
        body.put("fromTimestamp", from.toEpochMilli());
        body.put("toTimestamp", to.toEpochMilli());
        body.put("outputCompression", outputCompression);

        String response = lambdaInvoker.invoke(body, lambdaConfig.getConsolidatorName());
        if (response == null) {
            throw new RuntimeException("Invalid response");
        }
        try {
            return new ObjectMapper().readValue(response, new TypeReference<URL>() {});
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}