package cz.cvut.fit.hybledav.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for GCEasy.
 */
@Configuration
public class GCEasyConfig {

    /**
     * API key for GCEasy, configurable via application properties.
     */
    @Value("${gc-easy.api-key:#{null}}")
    private String apiKey;

    /**
     * Host URL for GCEasy, configurable via application properties.
     */
    @Value("${gc-easy.host:https://api.gceasy.io}")
    private String host;

    /**
     * Returns the API key for GCEasy.
     *
     * @return the API key
     */
    public String getApiKey() {
        return apiKey;
    }

    /**
     * Returns the host URL for GCEasy.
     *
     * @return the host URL
     */
    public String getHost() {
        return host;
    }
}