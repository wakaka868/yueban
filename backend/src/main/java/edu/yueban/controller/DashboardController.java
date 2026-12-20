package edu.yueban.controller;

import edu.yueban.service.PeriodRecordService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final PeriodRecordService service;

    public DashboardController(PeriodRecordService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return Map.of("recordCount", service.count());
    }
}
