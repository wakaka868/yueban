package edu.yueban.dto;

import java.time.LocalDate;
import java.util.List;

public class PeriodAnalysisResponse {

    // 是否具备足够数据进行预测
    private boolean sufficientData;

    // 历史经期开始记录数量
    private int recordCount;

    // 有效周期数量
    private int cycleCount;

    // 平均周期长度（天）
    private Double averageCycleLength;

    // 周期最短长度（天）
    private Integer shortestCycle;

    // 周期最长长度（天）
    private Integer longestCycle;

    // 周期长度波动范围（天）
    private Integer cycleVariation;

    // 预计下次经期开始日期
    private LocalDate predictedNextStartDate;

    // 预测区间开始日期
    private LocalDate predictionWindowStart;

    // 预测区间结束日期
    private LocalDate predictionWindowEnd;

    // 历史周期长度列表
    private List<Integer> cycleLengths;

    // 给用户看的分析提示
    private String message;

    public boolean isSufficientData() {
        return sufficientData;
    }

    public void setSufficientData(boolean sufficientData) {
        this.sufficientData = sufficientData;
    }

    public int getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(int recordCount) {
        this.recordCount = recordCount;
    }

    public int getCycleCount() {
        return cycleCount;
    }

    public void setCycleCount(int cycleCount) {
        this.cycleCount = cycleCount;
    }

    public Double getAverageCycleLength() {
        return averageCycleLength;
    }

    public void setAverageCycleLength(Double averageCycleLength) {
        this.averageCycleLength = averageCycleLength;
    }

    public Integer getShortestCycle() {
        return shortestCycle;
    }

    public void setShortestCycle(Integer shortestCycle) {
        this.shortestCycle = shortestCycle;
    }

    public Integer getLongestCycle() {
        return longestCycle;
    }

    public void setLongestCycle(Integer longestCycle) {
        this.longestCycle = longestCycle;
    }

    public Integer getCycleVariation() {
        return cycleVariation;
    }

    public void setCycleVariation(Integer cycleVariation) {
        this.cycleVariation = cycleVariation;
    }

    public LocalDate getPredictedNextStartDate() {
        return predictedNextStartDate;
    }

    public void setPredictedNextStartDate(LocalDate predictedNextStartDate) {
        this.predictedNextStartDate = predictedNextStartDate;
    }

    public LocalDate getPredictionWindowStart() {
        return predictionWindowStart;
    }

    public void setPredictionWindowStart(LocalDate predictionWindowStart) {
        this.predictionWindowStart = predictionWindowStart;
    }

    public LocalDate getPredictionWindowEnd() {
        return predictionWindowEnd;
    }

    public void setPredictionWindowEnd(LocalDate predictionWindowEnd) {
        this.predictionWindowEnd = predictionWindowEnd;
    }

    public List<Integer> getCycleLengths() {
        return cycleLengths;
    }

    public void setCycleLengths(List<Integer> cycleLengths) {
        this.cycleLengths = cycleLengths;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}