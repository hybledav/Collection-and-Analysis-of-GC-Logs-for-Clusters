package cz.cvut.fit.hybledav.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

/**
 * Configuration class for local files.
 */
@Configuration
public class LocalStorageConfig {

    /**
     * The parent directory path used for storing internal files,
     * configurable via application properties.
     */
    @Value("${parentDir}")
    private String parentDir;

    /**
     * Returns the parent directory as a Path object.
     *
     * @return the parent directory path
     */
    public Path getParentDir() {
        return Path.of(parentDir);
    }
}