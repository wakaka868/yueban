package edu.yueban.mapper;

import edu.yueban.entity.WellbeingRecord;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface WellbeingRecordMapper {
    List<WellbeingRecord> findAll();
    int insert(WellbeingRecord record);
    int deleteById(@Param("id") Long id);
    int countAll();
    WellbeingRecord findLatest();
}
