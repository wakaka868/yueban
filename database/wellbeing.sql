USE yueban;

CREATE TABLE IF NOT EXISTS wellbeing_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    record_date DATE NOT NULL COMMENT '状态记录日期',
    pain_level INT NOT NULL DEFAULT 0 COMMENT '腹痛程度0-10',
    headache_level INT NOT NULL DEFAULT 0 COMMENT '头痛程度0-10',
    fatigue_level INT NOT NULL DEFAULT 0 COMMENT '疲劳程度0-10',
    mood VARCHAR(20) NOT NULL COMMENT '情绪状态',
    sleep_hours DECIMAL(4,1) NOT NULL DEFAULT 8.0 COMMENT '睡眠时长',
    exercise_minutes INT NOT NULL DEFAULT 0 COMMENT '运动时长分钟',
    note VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_wellbeing_record_date (record_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
