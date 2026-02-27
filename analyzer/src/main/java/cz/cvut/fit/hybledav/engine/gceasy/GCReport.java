package cz.cvut.fit.hybledav.engine.gceasy;

import com.fasterxml.jackson.annotation.JsonProperty;
import cz.cvut.fit.hybledav.engine.AnalysisReport;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Represents a GC report from GCEasy.
 */

@Getter
@Setter
public class GCReport implements AnalysisReport {

  @JsonProperty("responseId")
  private String responseId;

  @JsonProperty("graphURL")
  private String graphURL;

  @Override
  public List<String> getProblems() {
    return problem;
  }

  @JsonProperty("isProblem")
  public boolean isProblem;
  boolean getIsProblem() {
    return isProblem;
  }
  @JsonProperty("problem")
  private List<String> problem;
  List<String> getProblem() {
    return problem;
  }
  @JsonProperty("jvmHeapSize")
  private JVMHeapSize jvmHeapSize;

  @JsonProperty("gcStatistics")
  private GCStatistics gcStatistics;

  @JsonProperty("gcDurationSummary")
  private GCDurationSummary gcDurationSummary;

  @Getter
  @Setter
  public static class JVMHeapSize {

    @JsonProperty("youngGen")
    private Gen youngGen;

    @JsonProperty("oldGen")
    private Gen oldGen;

    @JsonProperty("permGen")
    private Gen permGen;

    @JsonProperty("total")
    private Gen total;
  }

  @Getter
  @Setter
  public static class Gen {

    @JsonProperty("allocatedSize")
    private String allocatedSize;

    @JsonProperty("peakSize")
    private String peakSize;
  }

  @Getter
  @Setter
  public static class GCStatistics {

    @JsonProperty("totalCreatedBytes")
    private String totalCreatedBytes;

    @JsonProperty("measurementDuration")
    private String measurementDuration;

    @JsonProperty("avgAllocationRate")
    private String avgAllocationRate;

    @JsonProperty("avgPromotionRate")
    private String avgPromotionRate;

    @JsonProperty("minorGCCount")
    private int minorGCCount;

    @JsonProperty("minorGCTotalTime")
    private String minorGCTotalTime;

    @JsonProperty("minorGCAvgTime")
    private String minorGCAvgTime;

    @JsonProperty("minorGCAvgTimeStdDeviation")
    private String minorGCAvgTimeStdDeviation;

    @JsonProperty("minorGCMinTIme")
    private String minorGCMinTIme;

    @JsonProperty("minorGCMaxTime")
    private String minorGCMaxTime;

    @JsonProperty("minorGCIntervalAvgTime")
    private String minorGCIntervalAvgTime;

    @JsonProperty("fullGCCount")
    private int fullGCCount;

    @JsonProperty("fullGCTotalTime")
    private String fullGCTotalTime;

    @JsonProperty("fullGCAvgTime")
    private String fullGCAvgTime;

    @JsonProperty("fullGCAvgTimeStdDeviation")
    private String fullGCAvgTimeStdDeviation;

    @JsonProperty("fullGCMinTIme")
    private String fullGCMinTIme;

    @JsonProperty("fullGCMaxTime")
    private String fullGCMaxTime;

    @JsonProperty("fullGCIntervalAvgTime")
    private String fullGCIntervalAvgTime;
  }

  @Getter
  @Setter
  public static class GCDurationSummary {

    @JsonProperty("groups")
    private List<GCGroup> groups;
  }

  @Getter
  @Setter
  public static class GCGroup {

    @JsonProperty("start")
    private String start;

    @JsonProperty("end")
    private String end;

    @JsonProperty("numberOfGCs")
    private int numberOfGCs;
  }
}
