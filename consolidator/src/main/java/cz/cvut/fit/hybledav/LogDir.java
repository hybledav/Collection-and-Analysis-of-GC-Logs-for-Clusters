package cz.cvut.fit.hybledav;

import java.util.List;
import java.util.Map;

/**
 * Class representing a directory of logs with associated metadata.
 */
public class LogDir {
    private final Long startTime;
    private final Map<String, Blob> chunks;
    private final List<Blob> accumulators;
    private final String compression;

    /**
     * Constructs a LogDir object with the specified parameters.
     *
     * @param startTime the start time of the logs
     * @param chunks a map of log chunks
     * @param accumulators a list of accumulator blobs
     * @param compression the compression type used
     */
    public LogDir(Long startTime, Map<String, Blob> chunks, List<Blob> accumulators, String compression) {
        this.startTime = startTime;
        this.chunks = chunks;
        this.accumulators = accumulators;
        this.compression = compression;
    }

    /**
     * Gets the start time of the logs.
     *
     * @return the start time of the logs
     */
    public Long getStartTime() {
        return startTime;
    }

    /**
     * Gets the map of log chunks.
     *
     * @return the map of log chunks
     */
    public Map<String, Blob> getChunks() {
        return chunks;
    }

    /**
     * Gets the list of accumulator blobs.
     *
     * @return the list of accumulator blobs
     */
    public List<Blob> getAccumulators() {
        return accumulators;
    }

    /**
     * Gets the compression type used.
     *
     * @return the compression type used
     */
    public String getCompression() {
        return compression;
    }
}