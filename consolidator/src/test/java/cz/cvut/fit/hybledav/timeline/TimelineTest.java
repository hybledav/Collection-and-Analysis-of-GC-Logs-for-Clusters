package cz.cvut.fit.hybledav.timeline;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mockStatic;

import cz.cvut.fit.hybledav.Blob;
import cz.cvut.fit.hybledav.Helper;
import cz.cvut.fit.hybledav.LogDir;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import software.amazon.awssdk.services.s3.S3Client;

import java.time.Instant;
import java.util.List;
import java.util.Map;

class TimelineTest {
    private Timeline timeline;
    private LogDir mockLogDir;
    private TimelineInput mockInput;

    @BeforeEach
    void setUp() {
        timeline = new Timeline();
        mockLogDir = mock(LogDir.class);
        mockInput = mock(TimelineInput.class);
        timeline.client = mock(S3Client.class);
    }

    @Test
    void getTimelineOutput_withValidInput_returnsCorrectOutput() {
        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(anyString(), anyString(), any(S3Client.class)))
                    .thenReturn(mockLogDir);

            when(mockInput.getPrefix()).thenReturn("prefix");
            when(mockInput.getBucketName()).thenReturn("bucketName");
            when(mockLogDir.getCompression()).thenReturn("gzip");
            when(mockLogDir.getStartTime()).thenReturn(Instant.now().getEpochSecond());
            when(mockLogDir.getChunks()).thenReturn(Map.of("chunk1", new Blob("chunk1", Instant.now(), 1L)));
            when(mockLogDir.getAccumulators()).thenReturn(List.of(new Blob("acc1", Instant.now(), 1L)));

            TimelineOutput output = timeline.getTimelineOutput(mockInput);

            assertNotNull(output);
            assertEquals("gzip", output.getCompression());
            assertNotNull(output.getStartTime());
            assertEquals(1, output.getTimeline().size());
            assertEquals(1, output.getAccumulators().size());
        }
    }

    @Test
    void getTimelineOutput_withNoChunks_returnsEmptyTimeline() {
        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(anyString(), anyString(), any(S3Client.class)))
                    .thenReturn(mockLogDir);

            when(mockInput.getPrefix()).thenReturn("prefix");
            when(mockInput.getBucketName()).thenReturn("bucketName");
            when(mockLogDir.getChunks()).thenReturn(Map.of());

            TimelineOutput output = timeline.getTimelineOutput(mockInput);

            assertNotNull(output);
            assertTrue(output.getTimeline().isEmpty());
        }
    }

    @Test
    void getTimelineOutput_withNoAccumulators_returnsEmptyAccumulators() {
        try (MockedStatic<Helper> mockedHelper = mockStatic(Helper.class)) {
            mockedHelper.when(() -> Helper.getLogDir(anyString(), anyString(), any(S3Client.class)))
                    .thenReturn(mockLogDir);

            when(mockInput.getPrefix()).thenReturn("prefix");
            when(mockInput.getBucketName()).thenReturn("bucketName");
            when(mockLogDir.getAccumulators()).thenReturn(List.of());

            TimelineOutput output = timeline.getTimelineOutput(mockInput);

            assertNotNull(output);
            assertTrue(output.getAccumulators().isEmpty());
        }
    }
}