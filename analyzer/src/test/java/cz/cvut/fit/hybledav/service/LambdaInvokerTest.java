package cz.cvut.fit.hybledav.service;

import cz.cvut.fit.hybledav.config.AwsConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.InvokeRequest;
import software.amazon.awssdk.services.lambda.model.InvokeResponse;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LambdaInvokerTest {
    @Mock
    private LambdaClient lambdaClient;

    @Mock
    private AwsConfig awsConfig;

    @InjectMocks
    private LambdaInvoker lambdaInvoker;

    @Test
    void invokeShouldReturnLambdaResponse() {
        Map<Object, Object> inputMap = new HashMap<>();
        inputMap.put("key", "value");
        inputMap.put("bucketName", "testBucket");

        InvokeResponse mockResponse = InvokeResponse.builder()
                .payload(SdkBytes.fromString("{\"result\": \"success\"}", StandardCharsets.UTF_8))
                .build();

        when(lambdaClient.invoke(any(InvokeRequest.class))).thenReturn(mockResponse);

        String result = lambdaInvoker.invoke(inputMap, "testFunction");

        assertEquals("{\"result\": \"success\"}", result);
    }

    @Test
    void invokeWithInvalidInputShouldThrowRuntimeException() {
        Map<Object, Object> invalidInput = new HashMap<>();
        invalidInput.put("key", new Object());

        assertThrows(RuntimeException.class, () -> lambdaInvoker.invoke(invalidInput, "testFunction"));
    }
}