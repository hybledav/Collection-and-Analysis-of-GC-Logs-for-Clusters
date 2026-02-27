package cz.cvut.fit.hybledav.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for GCLA.
 */
@Configuration
public class GclaConfig {

    /**
     * Path where GCLA is located. (JAR file) Configurable via application properties.
     */
    @Value("${gcla.home:/analyzer/GCLogAnalyzer2.jar}")
    private String gclaHome;

    /**
     * Protocol prefix for GCLA, configurable via application properties.
     */
    @Value("${gcla.proto-prefix:gcla}")
    private String gclaProto;

    /**
     * Returns the GCLA home.
     *
     * @return the GCLA home
     */
    public String getGclaHome() {
        return gclaHome;
    }

    /**
     * Returns the GCLA protocol prefix with "://".
     *
     * @return the GCLA protocol prefix
     */
    public String getGclaProto() {
        return gclaProto + "://";
    }
}