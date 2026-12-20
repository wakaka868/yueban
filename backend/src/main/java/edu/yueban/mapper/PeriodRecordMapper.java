package edu.yueban.mapper;

import edu.yueban.entity.PeriodRecord;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface PeriodRecordMapper {
    List<PeriodRecord> findAll();
    int insert(PeriodRecord record);
    int deleteById(@Param("id") Long id);
    int countAll();
}
