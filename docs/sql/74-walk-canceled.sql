-- 기존 MySQL ENUM에 CANCELED가 없는 경우 새 서버 기동 전에 적용한다.
-- 기존 값의 순서와 NULL 허용 여부를 유지한다.
ALTER TABLE walk_sessions
    MODIFY COLUMN status ENUM('COMPLETED','END_CONFIRM','PAUSED','RUNNING','CANCELED') NOT NULL,
    MODIFY COLUMN status_before_confirm ENUM('COMPLETED','END_CONFIRM','PAUSED','RUNNING','CANCELED') NULL;
