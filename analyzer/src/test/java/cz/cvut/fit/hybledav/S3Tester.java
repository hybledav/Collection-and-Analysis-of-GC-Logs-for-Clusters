package cz.cvut.fit.hybledav;

import cz.cvut.fit.hybledav.S3.S3Adapter;
import lombok.Getter;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Duration;

public class S3Tester {
  private static final Logger logger = LoggerFactory.getLogger(S3Tester.class);
  @Getter
  private final String ACCESS_KEY = "hybledav";
  @Getter
  private final String SECRET_KEY = "testingPassword";
  @Getter
  private final String BUCKET_NAME = "hybledav-gc-logs";
  private final Integer PORT = 4566;
  @Getter
  private S3Adapter storage;
  @Getter
  private final GenericContainer<?> container;
  public S3Tester() {
    String localstackImage = "localstack/localstack:latest";

    this.container = new GenericContainer<>(DockerImageName.parse(localstackImage))
            .withExposedPorts(PORT)
            .withEnv("SERVICES", "s3")
            .withEnv("AWS_ACCESS_KEY_ID", ACCESS_KEY)
            .withEnv("AWS_SECRET_ACCESS_KEY", SECRET_KEY)
            .withEnv("DEFAULT_REGION", "us-east-1")
            .waitingFor(Wait.forLogMessage(".*Ready\\.\n", 1))
            .withStartupTimeout(Duration.ofMinutes(2));
  }

  public void stop() {
    container.stop();
  }

  public void start() {
    container.start();
    logger.info("Opening on: {}", this.getHttpEndpoint());
    this.storage = new S3Adapter(this.getHttpEndpoint(), ACCESS_KEY, SECRET_KEY, BUCKET_NAME);

    // wait needed to initialize bucket
    try {
      Thread.sleep(10000);
      container.execInContainer("awslocal", "s3", "mb", "s3://" + BUCKET_NAME);
    } catch (InterruptedException e) {
      logger.error("interrupted {}", e.getMessage());
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  public String getHttpEndpoint() {
    return "http://" +  container.getHost() + ":" + this.getPort();
  }

  public Integer getPort() {
    return container.getMappedPort(PORT);
  }
}

