package cz.cvut.fit.hybledav;

import static org.junit.jupiter.api.Assertions.*;
import static cz.cvut.fit.hybledav.utils.Helper.*;

import org.junit.jupiter.api.AfterEach;
import cz.cvut.fit.hybledav.S3.StorageAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class S3Test {
  private final S3Tester S3Tester = new S3Tester();
  private final String namespace = "default";
  @AfterEach
  public void tearDown() {
    S3Tester.stop();
  }

  @BeforeEach
  public void setUp() {
    S3Tester.start();
  }

  @Test
  public void putIntoS3() {
    StorageAdapter storage = S3Tester.getStorage();
    String pod_id = "workload123";
    String container_id = "container1";
    String run_id = Instant.now().toEpochMilli() + "";
    String blob = "testingBlob";
    String payload = "Hello World!\n";
    String objectPath = toObjectPath(namespace, pod_id, container_id, run_id, blob);
    storage.put(objectPath, payload);

    Map<String, Map<String, Map<String, Set<String>>>> allPods = storage.dumpItems();
    assertEquals(1, allPods.keySet().size());
    assertTrue(allPods.get(namespace).containsKey(pod_id));
    assertTrue(allPods.get(namespace).get(pod_id).get(container_id).contains(run_id));

    Optional<String> retrievedPayload = storage.getBlob(toObjectPath(namespace, pod_id, container_id, run_id, blob));
    assertEquals(payload, retrievedPayload.get());
  }
}
