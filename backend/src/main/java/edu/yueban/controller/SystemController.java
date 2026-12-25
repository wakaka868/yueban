package edu.yueban.controller;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
public class SystemController {
    private final JdbcTemplate jdbcTemplate;

    public SystemController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        try {
            jdbcTemplate.queryForObject("SELECT COUNT(*) FROM period_record", Integer.class);
            jdbcTemplate.queryForObject("SELECT COUNT(*) FROM wellbeing_record", Integer.class);
            return Map.of(
                    "database", true,
                    "tables", true,
                    "message", "后端接口正常，MySQL 已连接，经期与身心状态数据表均可访问。",
                    "status", "UP"
            );
        } catch (DataAccessException ex) {
            return Map.of(
                    "database", true,
                    "tables", false,
                    "message", "MySQL 已连接，但业务数据表缺失或不可访问。请执行 database/init.sql 和 database/wellbeing.sql。",
                    "status", "DEGRADED"
            );
        }
    }
}
