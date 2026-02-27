package cz.cvut.fit.hybledav.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cz.cvut.fit.hybledav.config.LambdaConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SpringBootTest
class LambdaServiceTest {
    @MockBean
    private LambdaConfig lambdaConfig;

    @MockBean
    private LambdaInvoker lambdaInvoker;

    @Autowired
    private LambdaService lambdaService;

    @BeforeEach
    void setUp() {
        lambdaInvoker = mock(LambdaInvoker.class);
        lambdaConfig = mock(LambdaConfig.class);
        lambdaService = new LambdaService(lambdaConfig, lambdaInvoker);
        lambdaService.lambdaInvoker = lambdaInvoker;
        lambdaService.lambdaConfig = lambdaConfig;
    }

    @Test
    void getLogsWithValidResponseReturnsLogs() {
        String response = "[\"log1\"]";
        when(lambdaInvoker.invoke(any(HashMap.class), any())).thenReturn(response);

        List<String> result = lambdaService.getLogs();

        assertNotNull(result);
        assertTrue(result.contains("log1"));
    }

    @Test
    void getLogsWithInvalidResponseThrowsRuntimeException() {
        String response = "invalid response";
        when(lambdaInvoker.invoke(any(HashMap.class), anyString())).thenReturn(response);

        assertThrows(RuntimeException.class, () -> lambdaService.getLogs());
    }

    @Test
    void getLogsWithIOExceptionThrowsRuntimeException() {
        when(lambdaInvoker.invoke(any(HashMap.class), anyString())).thenThrow(new RuntimeException(new IOException()));

        assertThrows(RuntimeException.class, () -> lambdaService.getLogs());
    }

    @Test
    void timelineWithValidResponseReturnsTimeline() {
        String response = "{\"key\": \"value\"}";
        when(lambdaInvoker.invoke(any(Map.class), any())).thenReturn(response);

        Map<String, Object> result = lambdaService.timeline("prefix");

        assertNotNull(result);
        assertEquals("value", result.get("key"));
    }

    @Test
    void timelineWithInvalidResponseThrowsRuntimeException() {
        String response = "invalid response";
        when(lambdaInvoker.invoke(any(Map.class), anyString())).thenReturn(response);

        assertThrows(RuntimeException.class, () -> lambdaService.timeline("prefix"));
    }

    @Test
    void timelineWithIOExceptionThrowsRuntimeException() {
        when(lambdaInvoker.invoke(any(Map.class), anyString())).thenThrow(new RuntimeException());

        assertThrows(RuntimeException.class, () -> lambdaService.timeline("prefix"));
    }

    @Test
    void getPresignedUrlWithoutConfigThrowsRuntimeException() {
        String prefix = "prefix";
        Instant from = Instant.now().minusSeconds(3600);
        Instant to = Instant.now();
        Boolean outputCompression = true;
        String response = "\"http://example.com\"";

        when(lambdaInvoker.invoke(any(HashMap.class), anyString())).thenReturn(response);
        assertThrows(RuntimeException.class, () -> lambdaService.getPresignedUrl(prefix, from, to, outputCompression));
    }

    @Test
    void getPresignedUrlWithInvalidResponseThrowsRuntimeException() {
        String prefix = "prefix";
        Instant from = Instant.now().minusSeconds(3600);
        Instant to = Instant.now();
        Boolean outputCompression = true;
        String response = "invalid response";

        when(lambdaInvoker.invoke(any(HashMap.class), anyString())).thenReturn(response);

        assertThrows(RuntimeException.class, () -> lambdaService.getPresignedUrl(prefix, from, to, outputCompression));
    }

    @Test
    void getPresignedUrlWithExceptionThrowsRuntimeException() {
        String prefix = "prefix";
        Instant from = Instant.now().minusSeconds(3600);
        Instant to = Instant.now();
        Boolean outputCompression = true;

        when(lambdaInvoker.invoke(any(HashMap.class), anyString())).thenThrow(new RuntimeException());

        assertThrows(RuntimeException.class, () -> lambdaService.getPresignedUrl(prefix, from, to, outputCompression));
    }
}