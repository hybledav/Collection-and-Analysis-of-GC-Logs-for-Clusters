package cz.cvut.fit.hybledav.timeline;

import java.util.List;

/**
 * Class representing the output of the timeline generation.
 */
public class TimelineOutput {
    private List<Long> timeline;
    private List<String> accumulators;
    private Long startTime;
    private String compression;

    /**
     * Gets the compression type used in the timeline.
     *
     * @return the compression type
     */
    public String getCompression() {
        return compression;
    }

    /**
     * Sets the compression type used in the timeline.
     *
     * @param compression the compression type
     */
    public void setCompression(String compression) {
        this.compression = compression;
    }

    /**
     * Gets the list of accumulators.
     *
     * @return the list of accumulators
     */
    public List<String> getAccumulators() {
        return accumulators;
    }

    /**
     * Sets the list of accumulators.
     *
     * @param accumulators the list of accumulators
     */
    public void setAccumulators(List<String> accumulators) {
        this.accumulators = accumulators;
    }

    /**
     * Gets the timeline as a list of timestamps.
     *
     * @return the timeline as a list of timestamps
     */
    public List<Long> getTimeline() {
        return timeline;
    }

    /**
     * Sets the timeline as a list of timestamps.
     *
     * @param timeline the timeline as a list of timestamps
     */
    public void setTimeline(List<Long> timeline) {
        this.timeline = timeline;
    }

    /**
     * Gets the start time of the timeline.
     *
     * @return the start time of the timeline
     */
    public Long getStartTime() {
        return startTime;
    }

    /**
     * Sets the start time of the timeline.
     *
     * @param startTime the start time of the timeline
     */
    public void setStartTime(Long startTime) {
        this.startTime = startTime;
    }
}