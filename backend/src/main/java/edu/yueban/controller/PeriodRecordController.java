
package edu.yueban.controller;

import edu.yueban.dto.PeriodAnalysisResponse;
import edu.yueban.dto.PeriodRecordRequest;
import edu.yueban.entity.PeriodRecord;
import edu.yueban.service.PeriodRecordService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/period-records")
public class PeriodRecordController {
    private final PeriodRecordService service;

    public PeriodRecordController(PeriodRecordService service) {
        this.service = service;
    }

    // 查询全部经期记录
    @GetMapping
    public List<PeriodRecord> list() {
        return service.list();
    }

    // 新增经期记录
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PeriodRecord create(@Valid @RequestBody PeriodRecordRequest request) {
        return service.create(request);
    }

    // 删除经期记录
    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        service.delete(id);
        return Map.of("message", "删除成功");
    }

    // 查询经期周期分析和预测结果
    @GetMapping("/analysis")
    public PeriodAnalysisResponse analysis() {
        return service.analyze();
    }
}
