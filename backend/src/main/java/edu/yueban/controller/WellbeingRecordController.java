package edu.yueban.controller;

import edu.yueban.dto.WellbeingRecordRequest;
import edu.yueban.dto.WellbeingSummaryResponse;
import edu.yueban.entity.WellbeingRecord;
import edu.yueban.service.WellbeingRecordService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wellbeing-records")
public class WellbeingRecordController {
    private final WellbeingRecordService service;

    public WellbeingRecordController(WellbeingRecordService service) {
        this.service = service;
    }

    @GetMapping
    public List<WellbeingRecord> list() {
        return service.list();
    }

    @PostMapping
    public WellbeingRecord create(@Valid @RequestBody WellbeingRecordRequest request) {
        return service.create(request);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        service.delete(id);
        return Map.of("message", "身心状态记录已删除");
    }

    @GetMapping("/summary")
    public WellbeingSummaryResponse summary() {
        return service.summary();
    }
}
