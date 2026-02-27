package cz.cvut.fit.hybledav.config;

import lombok.Getter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.lambda.LambdaClient;

/**
 * Configuration class for AWS.
 */
@Configuration
public class AwsConfig {
    /**
     * Default S3 bucket name.
     */
    public static final String DEFAULT_BUCKET_NAME = "gclogs";

    /**
     * Default AWS region.
     */
    public static final String DEFAULT_REGION = "us-east-1";

    /**
     * AWS region, configurable via application properties.
     */
    @Value("${aws.region:" + DEFAULT_REGION + "}")
    private String region;

    /**
     * S3 bucket, configurable via application properties.
     */
    @Value("${aws.s3.bucketName:" + DEFAULT_BUCKET_NAME + "}")
    @Getter
    private String bucketName;

    /**
     * AWS access key ID, configurable via application properties.
     */
    @Value("${aws.accessKeyId:accessKeyId}")
    private String accessKeyId;

    /**
     * AWS secret access key, configurable via application properties.
     */
    @Value("${aws.secretAccessKey:secretAccessKey}")
    private String secretAccessKey;


    /**
     * Creates and configures an AWS credentials provider bean.
     *
     * @return a configured AwsCredentialsProvider instance
     */
    @Bean
    public AwsCredentialsProvider awsCredentialsProvider() {
        if (!accessKeyId.equals("accessKeyId") && !secretAccessKey.equals("secretAccessKey")) {
            return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey));
        }
        return DefaultCredentialsProvider.create();
    }

    /**
     * Creates and configures an AWS Lambda client bean.
     *
     * @return a configured LambdaClient instance
     */
    @Bean
    public LambdaClient lambdaClient(AwsCredentialsProvider awsCredentialsProvider) {
        return LambdaClient.builder()
                .region(Region.of(region))
                .credentialsProvider(awsCredentialsProvider)
                .build();
    }
}