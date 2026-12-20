package edu.yueban.service;

import edu.yueban.dto.PeriodRecordRequest;
import edu.yueban.entity.PeriodRecord;
import edu.yueban.mapper.PeriodRecordMapper;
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
}
