
package edu.yueban.service;

import edu.yueban.dto.PeriodAnalysisResponse;
import edu.yueban.dto.PeriodRecordRequest;
import edu.yueban.entity.PeriodRecord;
import edu.yueban.mapper.PeriodRecordMapper;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PeriodRecordService {
    private final PeriodRecordMapper mapper;

    public PeriodRecordService(PeriodRecordMapper mapper) {
        this.mapper = mapper;
    }

    public List<PeriodRecord> list() {
        return mapper.findAll();
    }

    @Transactional
    public PeriodRecord create(PeriodRecordRequest request) {
        if (request.getEndDate() != null && request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("结束日期不能早于开始日期");
        }
        PeriodRecord record = new PeriodRecord();
        record.setStartDate(request.getStartDate());
        record.setEndDate(request.getEndDate());
        record.setFlowLevel(request.getFlowLevel() == null ? "MEDIUM" : request.getFlowLevel());
        record.setNote(request.getNote());
        mapper.insert(record);
        return record;
    }

    @Transactional
    public void delete(Long id) {
        if (mapper.deleteById(id) == 0) {
            throw new IllegalArgumentException("记录不存在或已删除");
        }
    }

    public int count() {
        return mapper.countAll();
    }

    // 分析历史周期并估算下一次经期
    public PeriodAnalysisResponse analyze() {
        PeriodAnalysisResponse result = new PeriodAnalysisResponse();
        LocalDate today = LocalDate.now();

        // 只使用不晚于今天的经期开始日期
        List<LocalDate> startDates = mapper.findAll().stream()
                .map(PeriodRecord::getStartDate)
                .filter(date -> date != null && !date.isAfter(today))
                .distinct()
                .sorted()
                .toList();

        result.setRecordCount(startDates.size());

        // 计算相邻经期开始日期之间的天数
        List<Integer> cycleLengths = new ArrayList<>();

        for (int i = 1; i < startDates.size(); i++) {
            long days = ChronoUnit.DAYS.between(
                    startDates.get(i - 1),
                    startDates.get(i)
            );

            // 仅保留15至60天之间的周期
            if (days >= 15 && days <= 60) {
                cycleLengths.add((int) days);
            }
        }

        result.setCycleLengths(cycleLengths);
        result.setCycleCount(cycleLengths.size());

        // 至少需要两个有效周期，即三次有效经期开始记录
        if (cycleLengths.size() < 2) {
            result.setSufficientData(false);
            result.setMessage("目前有效周期记录不足，建议继续记录至少两次经期开始日期，再查看周期分析。");
            return result;
        }

        int total = cycleLengths.stream()
                .mapToInt(Integer::intValue)
                .sum();

        double average = total * 1.0 / cycleLengths.size();

        int shortest = cycleLengths.stream()
                .min(Integer::compareTo)
                .orElse(0);

        int longest = cycleLengths.stream()
                .max(Integer::compareTo)
                .orElse(0);

        result.setAverageCycleLength(Math.round(average * 10.0) / 10.0);
        result.setShortestCycle(shortest);
        result.setLongestCycle(longest);
        result.setCycleVariation(longest - shortest);

        // 以最近一次有效经期开始日期为基准
        LocalDate latestStart = startDates.get(startDates.size() - 1);

        // 将平均周期四舍五入为整数天
        long averageDays = Math.round(average);

        LocalDate predictedDate = latestStart.plusDays(averageDays);

        result.setPredictedNextStartDate(predictedDate);
        result.setPredictionWindowStart(predictedDate.minusDays(3));
        result.setPredictionWindowEnd(predictedDate.plusDays(3));

        result.setSufficientData(true);
        result.setMessage("预测结果根据历史记录估算，仅供个人健康管理参考，不代表医学诊断或确定的经期日期。");

        return result;
    }
}
