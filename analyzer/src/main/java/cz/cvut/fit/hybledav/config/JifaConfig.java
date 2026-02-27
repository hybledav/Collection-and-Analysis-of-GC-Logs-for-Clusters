package cz.cvut.fit.hybledav.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for Eclipse Jifa.
 */
@Configuration
public class JifaConfig {

    /**
     * URL where Eclipse Jifa is running, configurable via application properties. This URL is used for uploading logs. It should be reachable by this pod.
     */
    @Value("${jifa.url.backend:#{null}}")
    private String backendUrl;


    /**
     * URL where Eclipse Jifa is running, configurable via application properties. This URL is used for the user interface. It should be reachable by analysts.
     */
    @Value("${jifa.url.frontend:#{null}}")
    private String frontendUrl;

    /**
     * Returns the backend URL of Eclipse Jifa.
     *
     * @return the backend Jifa URL
     */
    public String getBackendUrl() {
        return backendUrl;
    }

    /**
     * Returns the frontend URL of Eclipse Jifa.
     *
     * @return the Jifa frontend URL
     */
    public String getFrontendUrl() {
        return frontendUrl;
    }
}