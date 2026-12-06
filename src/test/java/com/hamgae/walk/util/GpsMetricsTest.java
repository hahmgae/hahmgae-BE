package com.hamgae.walk.util;

import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.entity.WalkPoint;
import com.hamgae.walk.entity.WalkSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GpsMetricsTest {

    private static final Instant T0 =
            Instant.parse("2026-12-02T01:00:00Z");

    // 테스트용 GPS 포인트 생성
    private WalkPoint point(
            int seq,
            int segmentNo,
            int secondsAfter,
            String latitude,
            String longitude,
            Integer accuracyM
    ) {
        return WalkPoint.create(
                1L,
                seq,
                segmentNo,
                T0.plusSeconds(secondsAfter),
                new BigDecimal(latitude),
                new BigDecimal(longitude),
                accuracyM == null ? null : BigDecimal.valueOf(accuracyM)
        );
    }

    @Test
    @DisplayName("정확도가 30m보다 큰 좌표는 제외하고, 30m 이하이거나 정확도가 없으면 유지한다")
    void validPoints_excludesLowAccuracy() {
        List<WalkPoint> points = List.of(
                point(0, 1, 0, "37.651200", "127.016400", 5),
                point(1, 1, 10, "37.651300", "127.016400", 50),
                point(2, 1, 20, "37.651400", "127.016400", 30),
                point(3, 1, 30, "37.651500", "127.016400", null)
        );

        List<WalkPoint> valid = GpsMetrics.validPoints(points);

        assertThat(valid)
                .extracting(p -> p.getId().getSeq())
                .containsExactly(0, 2, 3);
    }

    @Test
    @DisplayName("직전 유효 좌표 대비 초속 10m 이상으로 튄 좌표는 제외한다")
    void validPoints_excludesJump() {
        List<WalkPoint> points = List.of(
                point(0, 1, 0, "37.651200", "127.016400", 5),
                // 10초 만에 약 900m 이동
                point(1, 1, 10, "37.660000", "127.016400", 5),
                point(2, 1, 20, "37.651500", "127.016400", 5)
        );

        List<WalkPoint> valid = GpsMetrics.validPoints(points);

        assertThat(valid)
                .extracting(p -> p.getId().getSeq())
                .containsExactly(0, 2);
    }

    @Test
    @DisplayName("이동 거리는 제외된 좌표를 빼고 유효 좌표 사이 거리만 합산한다")
    void totalDistanceM_usesValidPointsOnly() {
        WalkPoint first = point(0, 1, 0, "37.651200", "127.016400", 5);
        WalkPoint last = point(3, 1, 30, "37.651800", "127.016900", 5);

        List<WalkPoint> points = List.of(
                first,
                point(1, 1, 10, "37.651500", "127.016600", 50),
                point(2, 1, 20, "37.660000", "127.016900", 5),
                last
        );

        BigDecimal expected = BigDecimal.valueOf(
                GpsMetrics.distanceBetween(first, last)
        ).setScale(2, RoundingMode.HALF_UP);

        assertThat(GpsMetrics.totalDistanceM(points))
                .isEqualByComparingTo(expected);
    }

    @Test
    @DisplayName("서로 다른 구간 사이의 거리는 합산하지 않는다")
    void totalDistanceM_excludesBetweenSegments() {
        WalkPoint a = point(0, 1, 0, "37.651200", "127.016400", 5);
        WalkPoint b = point(1, 1, 10, "37.651300", "127.016400", 5);
        WalkPoint c = point(2, 2, 100, "37.652000", "127.016400", 5);
        WalkPoint d = point(3, 2, 110, "37.652100", "127.016400", 5);

        BigDecimal expected = BigDecimal.valueOf(
                GpsMetrics.distanceBetween(a, b)
                        + GpsMetrics.distanceBetween(c, d)
        ).setScale(2, RoundingMode.HALF_UP);

        assertThat(GpsMetrics.totalDistanceM(List.of(a, b, c, d)))
                .isEqualByComparingTo(expected);
    }

    @Test
    @DisplayName("현재 속도는 활성 구간의 최근 유효 좌표 쌍으로 계산한다")
    void currentSpeedMps_running() {
        WalkSession session = WalkSession.start(
                1L, 7L, "콩이", WalkMode.GENERAL, null, null, T0
        );

        WalkPoint a = point(0, 1, 0, "37.651200", "127.016400", 5);
        WalkPoint b = point(1, 1, 10, "37.651500", "127.016400", 5);

        BigDecimal expected = BigDecimal.valueOf(
                GpsMetrics.distanceBetween(a, b) / 10.0
        ).setScale(3, RoundingMode.HALF_UP);

        assertThat(GpsMetrics.currentSpeedMps(session, List.of(a, b)))
                .isEqualByComparingTo(expected);
    }

    @Test
    @DisplayName("일시정지 중에는 현재 속도가 0이다")
    void currentSpeedMps_pausedIsZero() {
        WalkSession session = WalkSession.start(
                1L, 7L, "콩이", WalkMode.GENERAL, null, null, T0
        );
        session.pause(T0.plusSeconds(20));

        List<WalkPoint> points = List.of(
                point(0, 1, 0, "37.651200", "127.016400", 5),
                point(1, 1, 10, "37.651500", "127.016400", 5)
        );

        assertThat(GpsMetrics.currentSpeedMps(session, points))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }
}
