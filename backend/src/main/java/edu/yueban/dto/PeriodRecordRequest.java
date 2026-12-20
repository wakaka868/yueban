package edu.yueban.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class PeriodRecordRequest {
    @NotNull(message = "请选择经期开始日期")
    private LocalDate startDate;
    private LocalDate endDate;
    @Pattern(regexp = "LIGHT|MEDIUM|HEAVY", message = "经量选项无效")
    private String flowLevel = "MEDIUM";
    @Size(max = 500, message = "备注不能超过500字")
    private String note;

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getFlowLevel() { return flowLevel; }
    public void setFlowLevel(String flowLevel) { this.flowLevel = flowLevel; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
