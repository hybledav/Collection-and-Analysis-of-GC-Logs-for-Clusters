package cz.cvut.fit.hybledav.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cz.cvut.fit.hybledav.config.GCEasyConfig;
import cz.cvut.fit.hybledav.engine.gceasy.GCReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.MalformedURLException;
import java.net.URL;

@SpringBootTest
class GCEasyServiceTest {
    private GCEasyService gcEasyService;
    private GCEasyConfig mockConfig;

    @BeforeEach
    void setUp() {
        mockConfig = mock(GCEasyConfig.class);
        gcEasyService = new GCEasyService();
        gcEasyService.gcEasyConfig = mockConfig;
    }

    @Test
    void onApplicationReadyWithApiKeySetsUseAPITrue() {
        when(mockConfig.getApiKey()).thenReturn("dummyApiKey");
        when(mockConfig.getHost()).thenReturn("http://example.com");

        gcEasyService.onApplicationReady();

        assertTrue(gcEasyService.useAPI);
        assertEquals("http://example.com/analyzeGC?apiKey=dummyApiKey", gcEasyService.endpoint);
    }

    @Test
    void onApplicationReadyWithoutApiKeyLogsError() {
        when(mockConfig.getApiKey()).thenReturn(null);

        gcEasyService.onApplicationReady();
        assertFalse(gcEasyService.useAPI);
        assertThrows(RuntimeException.class, () -> {
            gcEasyService.analyze(new URL("http://example.com"), "none");
        });
    }

    @Test
    void createReportWithValidResponseReturnsGCReport() {
        String validResponse = getSampleResponse();
        GCReport report = gcEasyService.createReport(validResponse);

        assertNotNull(report.getGraphURL());
        assertNotNull(report.getProblems());
        assertNotNull(report.getResponseId());
        assertNotNull(report.getJvmHeapSize());
        assertNotNull(report.getGcStatistics());
        assertNotNull(report.getGcDurationSummary());
    }

    @Test
    void createReportWithInvalidResponseThrowsRuntimeException() {
        String invalidResponse = "invalid response";

        assertThrows(RuntimeException.class, () -> gcEasyService.createReport(invalidResponse));
    }

    private String getSampleResponse() {
        return "{\n" +
                "  \"responseId\": \"03d4eab6-2070-4081-a1dc-273e213c5175\",\n" +
                "  \"graphURL\": \"https://gceasy.io/diamondgc-report.jsp?p=c2hhcmVkLzIwMTcvMDIvOC8tLWVuY2xvc2VkX3NuYXBzaG90X25vX3F1ZXJpZXNfbGVzc190aHJlYWRzNi5sb2ctMTUtNDktMjQucHAtLTItMzMtMjI=&channel=WEB&s=t\",\n" +
                "  \"isProblem\": true,\n" +
                "  \"problem\": [\n" +
                "    \"Our analysis tells that your application is suffering from memory leak. It can cause OutOfMemoryError, JVM to freeze, poor response time and high CPU consumption.\"\n" +
                "  ],\n" +
                "  \"jvmHeapSize\": {\n" +
                "    \"youngGen\": {\n" +
                "      \"allocatedSize\": \"1.3 gb\",\n" +
                "      \"peakSize\": \"1.3 gb\"\n" +
                "    },\n" +
                "    \"oldGen\": {\n" +
                "      \"allocatedSize\": \"2.67 gb\",\n" +
                "      \"peakSize\": \"2.67 gb\"\n" +
                "    },\n" +
                "    \"permGen\": {\n" +
                "      \"allocatedSize\": \"285 mb\",\n" +
                "      \"peakSize\": \"214.54 mb\"\n" +
                "    },\n" +
                "    \"total\": {\n" +
                "      \"allocatedSize\": \"3.87 gb\",\n" +
                "      \"peakSize\": \"3.64 gb\"\n" +
                "    }\n" +
                "  },\n" +
                "  \"gcStatistics\": {\n" +
                "    \"totalCreatedBytes\": \"6.07 tb\",\n" +
                "    \"measurementDuration\": \"29 hrs 15 min 28 sec\",\n" +
                "    \"avgAllocationRate\": \"60.38 mb/sec\",\n" +
                "    \"avgPromotionRate\": \"284 kb/sec\",\n" +
                "    \"minorGCCount\": \"10566\",\n" +
                "    \"minorGCTotalTime\": \"3 min 40 sec 168 ms\",\n" +
                "    \"minorGCAvgTime\": \"21 ms\",\n" +
                "    \"minorGCAvgTimeStdDeviation\": \"6 ms\",\n" +
                "    \"minorGCMinTIme\": \"10 ms\",\n" +
                "    \"minorGCMaxTime\": \"90 ms\",\n" +
                "    \"minorGCIntervalAvgTime\": \"9 sec 755 ms\",\n" +
                "    \"fullGCCount\": \"1071\",\n" +
                "    \"fullGCTotalTime\": \"37 min 15 sec 829 ms\",\n" +
                "    \"fullGCAvgTime\": \"2 sec 88 ms\",\n" +
                "    \"fullGCAvgTimeStdDeviation\": \"793 ms\",\n" +
                "    \"fullGCMinTIme\": \"100 ms\",\n" +
                "    \"fullGCMaxTime\": \"4 sec 920 ms\",\n" +
                "    \"fullGCIntervalAvgTime\": \"1 min 38 sec 431 ms\"\n" +
                "  },\n" +
                "  \"gcDurationSummary\": {\n" +
                "    \"groups\": [\n" +
                "      {\n" +
                "        \"start\": \"0\",\n" +
                "        \"end\": \"1\",\n" +
                "        \"numberOfGCs\": 10622\n" +
                "      },\n" +
                "      {\n" +
                "        \"start\": \"1\",\n" +
                "        \"end\": \"2\",\n" +
                "        \"numberOfGCs\": 316\n" +
                "      },\n" +
                "      {\n" +
                "        \"start\": \"2\",\n" +
                "        \"end\": \"3\",\n" +
                "        \"numberOfGCs\": 565\n" +
                "      },\n" +
                "      {\n" +
                "        \"start\": \"3\",\n" +
                "        \"end\": \"4\",\n" +
                "        \"numberOfGCs\": 128\n" +
                "      },\n" +
                "      {\n" +
                "        \"start\": \"4\",\n" +
                "        \"end\": \"5\",\n" +
                "        \"numberOfGCs\": 6\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";
    }
}
