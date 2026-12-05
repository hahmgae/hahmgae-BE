package com.hamgae.walk.entity;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalkSessionTest {

    private static final Instant T0 =
            Instant.parse("2026-12-02T01:00:00Z");

    private WalkSession start() {
        return WalkSession.start(
                1L, 7L, "콩이", WalkMode.GENERAL, null, null, T0
        );
    }

    private void assertConflict(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    @DisplayName("산책을 시작하면 RUNNING, 구간 1, 거리 0이다")
    void start_running() {
        WalkSession session = start();

        assertThat(session.getStatus()).isEqualTo(WalkStatus.RUNNING);
        assertThat(session.getActiveSegmentNo()).isEqualTo(1);
        assertThat(session.getDistanceM()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("일시정지하면 그때까지의 활성 시간이 누적되고, 재개하면 새 구간이 시작된다")
    void pause_resume() {
        WalkSession session = start();

        session.pause(T0.plusSeconds(10));

        assertThat(session.getStatus()).isEqualTo(WalkStatus.PAUSED);
        assertThat(session.getActiveDurationMs()).isEqualTo(10_000L);

        // 일시정지 동안은 시간이 늘지 않음
        assertThat(session.activeDurationAt(T0.plusSeconds(100)))
                .isEqualTo(10_000L);

        session.resume(T0.plusSeconds(100));

        assertThat(session.getStatus()).isEqualTo(WalkStatus.RUNNING);
        assertThat(session.getActiveSegmentNo()).isEqualTo(2);
        assertThat(session.activeDurationAt(T0.plusSeconds(105)))
                .isEqualTo(15_000L);
    }

    @Test
    @DisplayName("일시정지 상태에서 다시 일시정지하면 CONFLICT")
    void pause_whenPaused_conflict() {
        WalkSession session = start();
        session.pause(T0.plusSeconds(10));

        assertConflict(() -> session.pause(T0.plusSeconds(20)));
    }

    @Test
    @DisplayName("진행 중에 종료 확인을 열고 취소하면 RUNNING으로 돌아가고 새 구간이 시작된다")
    void endConfirm_cancel_fromRunning() {
        WalkSession session = start();

        session.openEndConfirm(T0.plusSeconds(10));
        assertThat(session.getStatus()).isEqualTo(WalkStatus.END_CONFIRM);

        session.cancelEndConfirm(T0.plusSeconds(20));

        assertThat(session.getStatus()).isEqualTo(WalkStatus.RUNNING);
        assertThat(session.getActiveSegmentNo()).isEqualTo(2);
        assertThat(session.getActiveDurationMs()).isEqualTo(10_000L);
    }

    @Test
    @DisplayName("일시정지 중에 종료 확인을 열고 취소하면 PAUSED로 돌아간다")
    void endConfirm_cancel_fromPaused() {
        WalkSession session = start();
        session.pause(T0.plusSeconds(10));

        session.openEndConfirm(T0.plusSeconds(20));
        session.cancelEndConfirm(T0.plusSeconds(30));

        assertThat(session.getStatus()).isEqualTo(WalkStatus.PAUSED);
        assertThat(session.getActiveSegmentNo()).isEqualTo(1);
    }

    @Test
    @DisplayName("종료를 확정하면 COMPLETED가 되고 평균 속도가 계산된다")
    void complete() {
        WalkSession session = start();
        session.updateDistance(new BigDecimal("100.00"));

        session.openEndConfirm(T0.plusSeconds(50));
        session.complete(T0.plusSeconds(60));

        assertThat(session.getStatus()).isEqualTo(WalkStatus.COMPLETED);
        assertThat(session.getEndedAt()).isEqualTo(T0.plusSeconds(60));
        // 100m / 50초 = 2m/s
        assertThat(session.getAvgSpeedMps())
                .isEqualByComparingTo(new BigDecimal("2.000"));
    }

    @Test
    @DisplayName("종료 확인 없이 확정하면 CONFLICT")
    void complete_withoutConfirm_conflict() {
        WalkSession session = start();

        assertConflict(() -> session.complete(T0.plusSeconds(10)));
    }

    @Test
    @DisplayName("완료되지 않은 산책에 이름을 저장하면 CONFLICT")
    void saveName_notCompleted_conflict() {
        WalkSession session = start();

        assertConflict(() -> session.saveName("콩이와 도봉천"));
    }
}
