package cz.cvut.fit.hybledav.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.cvut.fit.hybledav.config.AwsConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.InvokeRequest;
import software.amazon.awssdk.services.lambda.model.InvokeResponse;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Service class for invoking AWS Lambda functions.
 */
@Service
public class LambdaInvoker {
    private final LambdaClient client;
    private final String bucketName;

    /**
     * Constructs a LambdaInvoker with the specified LambdaClient and AwsConfig.
     *
     * @param lambdaClient the AWS Lambda client
     * @param awsConfig the AWS configuration
     */
    @Autowired
    public LambdaInvoker(LambdaClient lambdaClient, AwsConfig awsConfig) {
        this.client = lambdaClient;
        this.bucketName = awsConfig.getBucketName();
    }

    /**
     * Invokes the specified AWS Lambda function with the given request body.
     *
     * @param body the request body as a map
     * @param functionName the name of the Lambda function to invoke
     * @return the response payload as a String
     */
    public String invoke(Map<Object, Object> body, String functionName) {
        try {
            body.put("bucketName", bucketName);
            String jsonInput = new ObjectMapper().writeValueAsString(body);
            InvokeRequest request = InvokeRequest.builder()
                    .functionName(functionName)
                    .payload(SdkBytes.fromString(jsonInput, StandardCharsets.UTF_8))
                    .build();

            InvokeResponse response = client.invoke(request);
            return response.payload().asString(StandardCharsets.UTF_8);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}