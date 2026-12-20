CREATE DATABASE IF NOT EXISTS yueban
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE yueban;

CREATE TABLE IF NOT EXISTS period_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    start_date DATE NOT NULL COMMENT '经期开始日期',
    end_date DATE NULL COMMENT '经期结束日期',
    flow_level VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' COMMENT '经量：LIGHT/MEDIUM/HEAVY',
    note VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_period_start_date (start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO period_record (start_date, end_date, flow_level, note)
SELECT '2026-10-03', '2026-10-07', 'MEDIUM', '初始化演示记录'
WHERE NOT EXISTS (SELECT 1 FROM period_record);
