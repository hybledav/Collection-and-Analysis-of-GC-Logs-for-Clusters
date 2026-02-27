package cz.cvut.fit.hybledav.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for AWS Lambdas.
 */
@Configuration
public class LambdaConfig {

    /**
     * Name of the list lambda, configurable via application properties.
     */
    @Value("${lambda.lister.name}")
    private String listerName;

    /**
     * Name of the timeline lambda, configurable via application properties.
     */
    @Value("${lambda.timeline.name}")
    private String timelineName;

    /**
     * Name of the consolidator lambda, configurable via application properties.
     */
    @Value("${lambda.consolidator.name}")
    private String consolidatorName;

    /**
     * Returns the name of the lister lambda.
     *
     * @return the lister lambda name
     */
    public String getListerName() {
        return listerName;
    }

    /**
     * Returns the name of the timeline lambda.
     *
     * @return the timeline lambda name
     */
    public String getTimelineName() {
        return timelineName;
    }

    /**
     * Returns the name of the consolidator lambda.
     *
     * @return the consolidator lambda name
     */
    public String getConsolidatorName() {
        return consolidatorName;
    }
}