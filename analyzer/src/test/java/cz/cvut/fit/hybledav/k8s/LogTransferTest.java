package cz.cvut.fit.hybledav.k8s;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.cvut.fit.hybledav.S3Tester;
import cz.cvut.fit.hybledav.consolidator.Consolidator;
import cz.cvut.fit.hybledav.S3.StorageAdapter;
import cz.cvut.fit.hybledav.consolidator.ConsolidatorInput;
import cz.cvut.fit.hybledav.utils.LoggingStopwatch;
import io.fabric8.kubernetes.api.model.*;
import io.fabric8.kubernetes.api.model.batch.v1.Job;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import io.fabric8.kubernetes.client.dsl.ScalableResource;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.opentest4j.TestAbortedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.core.JsonProcessingException;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static cz.cvut.fit.hybledav.k8s.K8sHelper.*;
import static cz.cvut.fit.hybledav.k8s.WaitingHelper.*;
import static org.junit.jupiter.api.Assertions.*;
import static cz.cvut.fit.hybledav.utils.Helper.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

public class LogTransferTest {
  private static final Logger logger = LoggerFactory.getLogger(LogTransferTest.class);
  private static KubernetesClient client;
  private static Job job;
  private static ScalableResource<Job> jobResource;
  private static Container workload;
  private static Container sidecar;
  private static String jobName;
  private StorageAdapter storage;
  private Consolidator consolidator;
  private static final String namespace = "log-transfer-test";
  private static final String workloadContainerImage = "workload-emulator"; // without prefix and tag
  private static final String sidecarContainerImage = "tailer"; // without prefix and tag
  private static final Duration uploadPeriod = Duration.ofSeconds(10);
  private static final Duration kubeTimeout = Duration.ofMinutes(5);
  private static final S3Tester s3Tester = new S3Tester();

  @BeforeAll
  public static void beforeAll() {
    if (System.getenv("CI_COMMIT_REF_NAME" ) != null) { // probably in a pipeline
      logger.info("Running in CI, skipping test!");
      throw new TestAbortedException("Skipping tests in CI.");
    }
    LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
    client = new KubernetesClientBuilder().build();
    try {
      createNamespaceIfNotExists(client, namespace);
    } catch (Exception e) {
      throw new RuntimeException("Error creating namespace, make sure you are running kubernetes locally!", e);
    }
    setupRoles(client, namespace);
    stopwatch.stop();
  }

  @AfterAll
  public static void afterAll() {
    LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
    if (client != null) {
      client.close();
    }
    stopwatch.stop();
  }

  @BeforeEach
  public void beforeEach() {
    LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
    s3Tester.start();
    job = buildJob(uploadPeriod, s3Tester, workloadContainerImage, sidecarContainerImage);
    jobName = job.getMetadata().getName();
    jobResource = client.batch().v1().jobs().inNamespace(namespace).withName(jobName);

    workload = job.getSpec().getTemplate().getSpec().getContainers().stream()
            .filter(container -> container.getName().equals(workloadContainerImage))
            .findFirst().orElseThrow(() -> new RuntimeException("resource not found"));
    sidecar = job.getSpec().getTemplate().getSpec().getContainers().stream()
            .filter(container -> container.getName().equals(sidecarContainerImage))
            .findFirst().orElseThrow(() -> new RuntimeException("resource not found"));

    shutdownJobs(jobResource, kubeTimeout); // prevention

    this.storage = s3Tester.getStorage();
    this.consolidator = new Consolidator();
    this.consolidator.setClient(s3Tester.getStorage().getClient());
    this.consolidator.setPresigner(s3Tester.getStorage().getPresigner());
    stopwatch.stop();
  }

  @AfterEach
  public void afterEach() {
    LoggingStopwatch stopwatch = new LoggingStopwatch(logger);
    s3Tester.stop();
    shutdownJobs(jobResource, kubeTimeout);
    stopwatch.stop();
  }

  static Stream<Arguments> provideTestCases() {
    Stream.Builder<Arguments> testCases = Stream.builder();
    CompressionStrategy[] compressionStrategies = CompressionStrategy.values();
    for (int i = 0; i < 1; i++) {
      testCases.accept(arguments(1, 1, WaitingConditions.JOB, WaitingStrategy.BUSY_WAIT, compressionStrategies[i % compressionStrategies.length], Duration.ofSeconds(i * 10L % 60).plusSeconds(1)));
    }
    return testCases.build();
  }

  @ParameterizedTest
  @MethodSource("cz.cvut.fit.hybledav.k8s.LogTransferTest#provideTestCases")
  void logTransfer(Integer podCount, Integer containerCount,  WaitingConditions waitCondition, WaitingStrategy waitingStrategy, CompressionStrategy compressionStrategy, Duration uploadPeriod) throws InterruptedException {
    logger.info("Using {} pod replicas and {} containers in each", podCount, containerCount);

    sidecar.getEnv().stream().filter(envVar -> envVar.getName().equals("COMPRESSION")).findFirst().ifPresent(envVar -> envVar.setValue(compressionStrategy.name()));
    sidecar.getEnv().stream().filter(envVar -> envVar.getName().equals("UPLOAD_INTERVAL")).findFirst().ifPresent(envVar -> envVar.setValue(String.valueOf(uploadPeriod.toSeconds())));

    job.getSpec().setCompletions(podCount);
    job.getSpec().setParallelism(podCount);

    List<String> workloadNames = new ArrayList<>(List.of(workloadContainerImage));
    for (int i = 1; i < containerCount; i++) {
      String newName = workloadContainerImage + i;
      job.getSpec().getTemplate().getSpec().getContainers().add(copyContainer(workload, newName));
      workloadNames.add(newName);
    }

    client.batch().v1().jobs().inNamespace(namespace).resource(job).create();
    logger.info("Job created");

    Predicate<Job> predicate = job -> jobIsFinished(client, namespace, jobName);
    try {
      switch (waitCondition) {
          case WORKLOAD ->
            predicate = job -> allWorkloadsFinished(client, workloadNames, namespace, jobName);
          case JOB ->
            predicate = job -> jobIsFinished(client, namespace, jobName);
      }
      logger.info("Using wait condition: {}", waitCondition);
      long secondsTimeout = calculateSecondsTimeout(podCount, containerCount) + 30;
      switch (waitingStrategy) {
        case BUSY_WAIT -> busyWait(predicate, secondsTimeout, job, logger);
        case WAITABLE -> jobResource.waitUntilCondition(predicate, secondsTimeout, TimeUnit.SECONDS);
      }
    } catch (Exception e) {
      logger.error(e.getMessage());
      if (!predicate.test(job)) {
        throw new RuntimeException("wait condition failed!");
      }
      logger.warn("pods finished but wait condition failed to register");
    }

    logger.info("wait condition finished");
    if (waitCondition == WaitingConditions.WORKLOAD) {
      logger.info("Waiting for last uploads");
        Thread.sleep(uploadPeriod.toMillis() * 2);
    }
    Map<String, Map<String, Map<String, Set<String>>>> logs = storage.dumpItems();

    printLogStructure(logs);

    var podResource = client.pods().inNamespace(namespace);
    var pods = podResource.list().getItems();
    for (Pod pod : pods) {
      if (pod.getMetadata().getOwnerReferences().stream().anyMatch(ref -> ref.getName().equals(jobName))) {
        String pod_id = pod.getMetadata().getName().replace('-', '_');
        for (String container_id : workloadNames) {
          String[] workloadStdout = podResource.withName(pod.getMetadata().getName()).inContainer(container_id).getLog().split("BEGINNING GC LOG");
          String sidecarStdout = podResource.withName(pod.getMetadata().getName()).inContainer(sidecarContainerImage).getLog();
          logger.info("Sidecar {}", sidecarStdout.trim());
          logger.info("Main container {}", workloadStdout[0].trim());

          assertEquals(pods.size(), logs.get(namespace).keySet().size());
          assertFalse(logs.get(namespace).get(pod_id).isEmpty());
          assertFalse(logs.get(namespace).get(pod_id).get(container_id).isEmpty());
          String run = logs.get(namespace).get(pod_id).get(container_id).stream().findFirst().orElseThrow(() -> new RuntimeException("Unable to obtain run"));
          String path = toPrefixPath(namespace, pod_id, container_id, run);

          logger.info("Path: {}", path);

          ConsolidatorInput consolidatorInput = createConsolidatorInput(path);
          URL presigned = consolidator.consolidate(consolidatorInput);
          try {
            logger.info("Presigned URL: {}", presigned.toString());
            String accumulatedGcLog = fetchContentFromUrl(presigned).strip();
            String actualGcLog = workloadStdout[1].trim();
            logger.info("Length of actualGcLog: {}", actualGcLog.length());
            logger.info("Length of accumulatedGcLog: {}", accumulatedGcLog.length());
            assertFalse(actualGcLog.isEmpty());
            assertEquals(actualGcLog, accumulatedGcLog);
          } catch (IOException e) {
            logger.error("Error getting presigned URL", e);
            fail();
          }
        }
      }
    }
    logger.info("Test passed!");
  }

  private static @NotNull ConsolidatorInput createConsolidatorInput(String path) {
    ConsolidatorInput consolidatorInput = new ConsolidatorInput();
    consolidatorInput.setBucketName(s3Tester.getBUCKET_NAME());
    consolidatorInput.setFromTimestamp(0L);
    consolidatorInput.setToTimestamp(Long.MAX_VALUE);
    consolidatorInput.setPrefix(path);
    consolidatorInput.setOutputCompression(false);
    return consolidatorInput;
  }

  private static void printLogStructure(Map<String, Map<String, Map<String, Set<String>>>> logs) {
    try {
      ObjectMapper objectMapper = new ObjectMapper();
      String jsonLogs = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(logs);
      logger.info("Logs in JSON format: {}", jsonLogs);
    } catch (JsonProcessingException e) {
      logger.error("Error converting logs to JSON", e);
    }
  }

  private static String fetchContentFromUrl(URL url) throws IOException {
    HttpURLConnection connection = (HttpURLConnection) url.openConnection();
    connection.setRequestMethod("GET");

    if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
        return streamToString(connection.getInputStream());
    } else {
      connection.disconnect();
      throw new RuntimeException("Failed to download the file. Response code: " + connection.getResponseCode());
    }
  }
}
