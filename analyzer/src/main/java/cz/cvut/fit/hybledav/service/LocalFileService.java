package cz.cvut.fit.hybledav.service;

import cz.cvut.fit.hybledav.config.LocalStorageConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.file.Path;

/**
 * Service class for handling local files.
 */
@Service
public class LocalFileService {
    @Autowired
    private LocalStorageConfig localStorageConfig;

    /**
     * Generates a path for the file based on the given prefix and subdirectory.
     *
     * @param prefix the prefix for the file
     * @param subDir the subdirectory where the file will be stored
     * @return the generated path for the file
     */
    public Path pathFromPrefix(String prefix, String subDir) {
        Path parentDir = localStorageConfig.getParentDir();
        Path logsDir = parentDir.resolve(subDir);
        String logFileName = prefix.replace("/", "-");
        return logsDir.resolve(logFileName);
    }
}