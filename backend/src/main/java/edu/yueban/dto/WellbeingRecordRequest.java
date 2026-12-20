package edu.yueban.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class WellbeingRecordRequest {
    @NotNull(message = "请选择记录日期")
    private LocalDate recordDate;
    @NotNull @Min(0) @Max(10)
    private Integer painLevel;
    @NotNull @Min(0) @Max(10)
    private Integer headacheLevel;
    @NotNull @Min(0) @Max(10)
    private Integer fatigueLevel;
    @NotBlank(message = "请选择情绪状态")
    private String mood;
    @NotNull @DecimalMin("0.0") @DecimalMax("24.0")
    private BigDecimal sleepHours;
    @NotNull @Min(0) @Max(1440)
    private Integer exerciseMinutes;
    @Size(max = 500)
    private String note;

    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
    public Integer getPainLevel() { return painLevel; }
    public void setPainLevel(Integer painLevel) { this.painLevel = painLevel; }
    public Integer getHeadacheLevel() { return headacheLevel; }
    public void setHeadacheLevel(Integer headacheLevel) { this.headacheLevel = headacheLevel; }
    public Integer getFatigueLevel() { return fatigueLevel; }
    public void setFatigueLevel(Integer fatigueLevel) { this.fatigueLevel = fatigueLevel; }
    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }
    public BigDecimal getSleepHours() { return sleepHours; }
    public void setSleepHours(BigDecimal sleepHours) { this.sleepHours = sleepHours; }
    public Integer getExerciseMinutes() { return exerciseMinutes; }
    public void setExerciseMinutes(Integer exerciseMinutes) { this.exerciseMinutes = exerciseMinutes; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
