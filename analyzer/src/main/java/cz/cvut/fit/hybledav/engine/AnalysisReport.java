package cz.cvut.fit.hybledav.engine;

import java.util.List;

/**
 * Interface representing an analysis report.
 */
public interface AnalysisReport {

    /**
     * Returns a list of problems identified in the analysis report.
     *
     * @return a list of problems
     */
    List<String> getProblems();
}