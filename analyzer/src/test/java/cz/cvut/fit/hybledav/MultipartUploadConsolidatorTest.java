package cz.cvut.fit.hybledav;

import cz.cvut.fit.hybledav.consolidator.Consolidator;
import cz.cvut.fit.hybledav.S3.S3Adapter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

public class MultipartUploadConsolidatorTest {
    private final S3Tester s3Tester = new S3Tester();
    @AfterEach
    public void tearDown() {
        s3Tester.stop();
    }

    @BeforeEach
    public void setUp() {
        s3Tester.start();
    }

    static Stream<Arguments> provideTestCases() {
        Stream.Builder<Arguments> testCases = Stream.builder();
        testCases.accept(arguments(49, (int) (1.3 * 1024 * 1024)));
        return testCases.build();
    }

    @ParameterizedTest
    @MethodSource("cz.cvut.fit.hybledav.MultipartUploadConsolidatorTest#provideTestCases")
    public void consolidateTest(Integer numberOfChunks, Integer chunkSize) {
        S3Adapter storage = s3Tester.getStorage();
        List<Blob> chunks = new ArrayList<>();
        for (int i = 0; i < numberOfChunks; i++) {
            String blob = i + "";
            String payload = generateLargeString(chunkSize);
            storage.put(blob, payload);
            chunks.add(new Blob(blob, Instant.now().minusSeconds(i), 1L));
        }

        String accumulator = "ACC";
        Instant start = Instant.now();
        Consolidator.multipartUpload(storage.getBucket(), chunks, accumulator, storage.getClient(), "none", false);
        System.out.println("Consolidation took: " + (Instant.now().toEpochMilli() - start.toEpochMilli()) + "ms");

        Collection<S3Object> items = storage.getItems("");
        assertEquals(numberOfChunks + 1, items.size());
        assertTrue(items.stream().anyMatch(s3Object -> s3Object.key().equals(accumulator)));
        String consolidate = storage.getBlob(accumulator).get();
        String manualConsolidate = chunks.stream().map(blob -> blob.getContent(storage.getBucket(), storage.getClient())).reduce("", String::concat);
        System.out.println("length manual:" + manualConsolidate.length() + " , retrieved:" + consolidate.length());
        assertEquals(manualConsolidate, consolidate);
        System.out.println("Test passed");
    }

    // using A which is 1 byte
    private static String generateLargeString(int sizeInBytes) {
        StringBuilder sb = new StringBuilder(sizeInBytes);
        Random random = new Random();
        for (int i = 0; i < sizeInBytes; i++) {
            sb.append((char) ('A' + random.nextInt(26)));
        }
        sb.append('\n');
        return sb.toString();
    }
}
