package cz.cvut.fit.hybledav.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cz.cvut.fit.hybledav.config.JifaConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;

@SpringBootTest
class JifaUploaderTest {
    @Autowired
    private JifaUploader jifaUploader;

    @Autowired
    private JifaConfig jifaConfig;

    private HttpClient mockClient;

    @BeforeEach
    void setUp() {
        jifaConfig = mock(JifaConfig.class);
        mockClient = mock(HttpClient.class);
        jifaUploader = new JifaUploader();
        jifaUploader.jifaConfig = jifaConfig;
        jifaUploader.client = mockClient;
    }

    @Test
    void uploadWithValidUrlReturnsExpectedUrl() throws Exception {
        URL url = new URL("http://example.com");
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        HttpResponse<String> mockTransferResponse = mock(HttpResponse.class);
        when(mockTransferResponse.body()).thenReturn("123");
        HttpResponse<String> mockStatusResponse = mock(HttpResponse.class);
        when(mockStatusResponse.body()).thenReturn("{\"state\":\"SUCCESS\",\"fileId\":456}");
        HttpResponse<String> mockUniqueNameResponse = mock(HttpResponse.class);
        when(mockUniqueNameResponse.body()).thenReturn("{\"uniqueName\":\"420\"}");

        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockTransferResponse)
                .thenReturn(mockStatusResponse)
                .thenReturn(mockUniqueNameResponse);

        String result = jifaUploader.upload(url);

        assertEquals("http://jifa.com/gc-log-analysis/420", result);
    }

    @Test
    void uploadWithTransferFailureThrowsRuntimeException() throws Exception {
        URL url = new URL("http://example.com");
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenThrow(new IOException());

        assertThrows(RuntimeException.class, () -> jifaUploader.upload(url));
    }

    @Test
    void checkTransferStatusWithTimeoutThrowsRuntimeException() throws Exception {
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        HttpResponse<String> mockStatusResponse = mock(HttpResponse.class);
        when(mockStatusResponse.body()).thenReturn("{\"state\":\"IN_PROGRESS\"}");
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockStatusResponse);

        assertThrows(RuntimeException.class, () -> jifaUploader.checkTransferStatus(123));
    }

    @Test
    void retrieveUniqueNameWithValidFileIdReturnsUniqueName() throws Exception {
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        HttpResponse<String> mockUniqueNameResponse = mock(HttpResponse.class);
        when(mockUniqueNameResponse.body()).thenReturn("{\"uniqueName\":\"unique-file-name\"}");
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockUniqueNameResponse);

        String result = jifaUploader.retrieveUniqueName(456);

        assertEquals("unique-file-name", result);
    }

    @Test
    void retrieveUniqueNameWithIOExceptionThrowsRuntimeException() throws Exception {
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenThrow(new IOException());

        assertThrows(RuntimeException.class, () -> jifaUploader.retrieveUniqueName(456));
    }

    @Test
    void transferWithValidRequestReturnsTransferId() throws Exception {
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        HttpResponse<String> mockTransferResponse = mock(HttpResponse.class);
        when(mockTransferResponse.body()).thenReturn("123");
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockTransferResponse);

        int transferId = jifaUploader.transfer(new HashMap<>());
        assertEquals(123, transferId);
    }

    @Test
    void transferWithInvalidResponseThrowsNumberFormatException() throws Exception {
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        HttpResponse<String> mockTransferResponse = mock(HttpResponse.class);
        when(mockTransferResponse.body()).thenReturn("invalid-id");
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockTransferResponse);

        assertThrows(NumberFormatException.class, () -> jifaUploader.transfer(new HashMap<>()));
    }

    @Test
    void checkTransferStatusWithInvalidResponseThrowsRuntimeException() throws Exception {
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        HttpResponse<String> mockStatusResponse = mock(HttpResponse.class);
        when(mockStatusResponse.body()).thenReturn("{\"state\":\"SUCCESS\"}"); // Missing fileId
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockStatusResponse);

        assertThrows(RuntimeException.class, () -> jifaUploader.checkTransferStatus(123));
    }

    @Test
    void retrieveUniqueNameWithInvalidResponseThrowsRuntimeException() throws Exception {
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        HttpResponse<String> mockUniqueNameResponse = mock(HttpResponse.class);
        when(mockUniqueNameResponse.body()).thenReturn("{}"); // Missing uniqueName
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(mockUniqueNameResponse);

        assertThrows(RuntimeException.class, () -> jifaUploader.retrieveUniqueName(456));
    }

    @Test
    void uploadWithInterruptedExceptionThrowsRuntimeException() throws Exception {
        URL url = new URL("http://example.com");
        when(jifaConfig.getBackendUrl()).thenReturn("http://jifa.com");
        when(jifaConfig.getFrontendUrl()).thenReturn("http://jifa.com");

        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new InterruptedException());

        assertThrows(RuntimeException.class, () -> jifaUploader.upload(url));
    }
}