package cz.cvut.fit.hybledav.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cz.cvut.fit.hybledav.config.GclaConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

@SpringBootTest
class GclaServiceTest {
    @Autowired
    private GclaService gclaService;

    @Autowired
    private LocalFileService localFileService;

    @Autowired
    private LambdaService lambdaService;

    @Autowired
    private GclaConfig gclaConfig;

    @BeforeEach
    void setUp() {
        localFileService = mock(LocalFileService.class);
        lambdaService = mock(LambdaService.class);
        gclaConfig = mock(GclaConfig.class);
        gclaService = new GclaService();
        gclaService.localFileService = localFileService;
        gclaService.lambdaService = lambdaService;
        gclaService.gclaConfig = gclaConfig;
    }

    @Test
    void getHtmlRedirectWithValidUrlReturnsHtml() throws Exception {
        URL presigned = new URL("http://example.com");
        when(gclaConfig.getGclaProto()).thenReturn("gcla://");

        String result = gclaService.getHtmlRedirect(presigned);

        assertTrue(result.contains("http://example.com"));
        assertTrue(result.contains(gclaConfig.getGclaProto() + "http://example.com"));
    }

    @Test
    void generateExportWithEmptyUrlThrowsRuntimeException() throws MalformedURLException {
        String prefix = "prefix";
        Long from = Instant.now().minusSeconds(3600).toEpochMilli();
        Long to = Instant.now().toEpochMilli();
        Path targetHtmlDir = Path.of("gcla2exports", prefix + from + "-" + to);
        URL presigned = new URL("http://example.com");
        when(localFileService.pathFromPrefix(anyString(), anyString())).thenReturn(targetHtmlDir);
        when(lambdaService.getPresignedUrl(anyString(), any(Instant.class), any(Instant.class), anyBoolean())).thenReturn(presigned);
        when(gclaConfig.getGclaHome()).thenReturn("gcla.jar");

        try (MockedStatic<Files> filesMock = mockStatic(Files.class)) {
            filesMock.when(() -> Files.exists(targetHtmlDir)).thenReturn(false);
            filesMock.when(() -> Files.createDirectories(targetHtmlDir)).thenReturn(targetHtmlDir);

            assertThrows(RuntimeException.class, () -> gclaService.generateExport(prefix, from, to));
            filesMock.verify(() -> Files.createDirectories(targetHtmlDir), times(1));
        }
    }

    @Test
    void generateExportWithExistingDirectoryReturnsPath() {
        String prefix = "prefix";
        Long from = Instant.now().minusSeconds(3600).toEpochMilli();
        Long to = Instant.now().toEpochMilli();
        Path targetHtmlDir = Path.of("gcla2exports", prefix + from + "-" + to);
        when(localFileService.pathFromPrefix(anyString(), anyString())).thenReturn(targetHtmlDir);

        try (MockedStatic<Files> filesMock = mockStatic(Files.class)) {
            filesMock.when(() -> Files.exists(targetHtmlDir)).thenReturn(true);

            Path result = gclaService.generateExport(prefix, from, to);

            assertEquals(targetHtmlDir, result);
            filesMock.verify(() -> Files.createDirectories(targetHtmlDir), never());
        }
    }

    @Test
    void generateExportWithIOExceptionThrowsRuntimeException() throws Exception {
        String prefix = "prefix";
        Long from = Instant.now().minusSeconds(3600).toEpochMilli();
        Long to = Instant.now().toEpochMilli();
        Path targetHtmlDir = Path.of("gcla2exports", prefix + from + "-" + to);
        URL presigned = new URL("http://example.com");
        when(localFileService.pathFromPrefix(anyString(), anyString())).thenReturn(targetHtmlDir);
        when(lambdaService.getPresignedUrl(anyString(), any(Instant.class), any(Instant.class), anyBoolean())).thenReturn(presigned);
        when(gclaConfig.getGclaHome()).thenReturn("gcla.jar");

        try (MockedStatic<Files> filesMock = mockStatic(Files.class)) {
            filesMock.when(() -> Files.exists(targetHtmlDir)).thenReturn(false);
            filesMock.when(() -> Files.createDirectories(targetHtmlDir)).thenThrow(new IOException());

            assertThrows(RuntimeException.class, () -> gclaService.generateExport(prefix, from, to));
        }
    }
}
