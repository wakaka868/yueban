package edu.yueban.service;

import edu.yueban.dto.WellbeingRecordRequest;
import edu.yueban.dto.WellbeingSummaryResponse;
import edu.yueban.entity.WellbeingRecord;
import edu.yueban.mapper.WellbeingRecordMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WellbeingRecordService {
    private static final Set<String> MOODS =
            Set.of("CALM", "HAPPY", "ANXIOUS", "LOW", "IRRITABLE", "TIRED");
    private final WellbeingRecordMapper mapper;

    public WellbeingRecordService(WellbeingRecordMapper mapper) {
        this.mapper = mapper;
    }

    public List<WellbeingRecord> list() {
        return mapper.findAll();
    }

    @Transactional
    public WellbeingRecord create(WellbeingRecordRequest request) {
        if (request.getRecordDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("记录日期不能晚于今天");
        }
        if (!MOODS.contains(request.getMood())) {
            throw new IllegalArgumentException("情绪选项无效");
        }
        WellbeingRecord record = new WellbeingRecord();
        record.setRecordDate(request.getRecordDate());
        record.setPainLevel(request.getPainLevel());
        record.setHeadacheLevel(request.getHeadacheLevel());
        record.setFatigueLevel(request.getFatigueLevel());
        record.setMood(request.getMood());
        record.setSleepHours(request.getSleepHours());
        record.setExerciseMinutes(request.getExerciseMinutes());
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

    public WellbeingSummaryResponse summary() {
        WellbeingSummaryResponse response = new WellbeingSummaryResponse();
        response.setRecordCount(mapper.countAll());
        response.setLatestRecord(mapper.findLatest());
        return response;
    }
}
