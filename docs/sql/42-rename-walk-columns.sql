-- Issue #42 | MySQL 8.0 이상, 기존 스키마를 사용하는 DB에서만 수동 실행
-- 서버를 중지하고 백업한 뒤 대상 DB와 기존 컬럼을 확인한다.
-- 새 컬럼과 기존 컬럼이 모두 있거나 일부만 변경된 경우 일괄 실행하지 않는다.
-- 각 ALTER TABLE은 암묵적으로 커밋된다. 새 버전의 서버를 시작하기 전에 적용한다.
-- RENAME COLUMN은 기존 데이터와 자료형, NULL 허용 여부, 기본값을 유지한다.

ALTER TABLE walk_types
    RENAME COLUMN expected_distancem TO expected_distance_m,
    RENAME COLUMN expected_durations TO expected_duration_s;

ALTER TABLE courses
    RENAME COLUMN distancem TO distance_m,
    RENAME COLUMN expected_durations TO expected_duration_s;

ALTER TABLE walk_points
    RENAME COLUMN accuracym TO accuracy_m;

ALTER TABLE walk_sessions
    RENAME COLUMN distancem TO distance_m;
