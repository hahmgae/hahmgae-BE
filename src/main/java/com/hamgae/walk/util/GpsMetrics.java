package com.hamgae.walk.util;

import com.hamgae.walk.entity.WalkPoint;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class GpsMetrics {

    private static final double EARTH_RADIUS_M = 6371000.0;

    // 측정 정확도가 이 값(m)보다 크면 오차가 큰 좌표로 제외
    private static final BigDecimal MAX_ACCURACY_M =
            BigDecimal.valueOf(30);

    // 직전 유효 좌표 대비 속도가 이 값(m/s) 이상이면 튄 좌표로 제외
    private static final double MAX_SPEED_MPS = 10.0;

    private GpsMetrics() {}

    // 두 GPS 좌표 사이의 거리(m)
    public static double distanceBetween(
            WalkPoint from,
            WalkPoint to
    ) {
        double lat1 = Math.toRadians(
                from.getLatitude().doubleValue());

        double lat2 = Math.toRadians(
                to.getLatitude().doubleValue());

        double deltaLat = lat2 - lat1;

        double deltaLon = Math.toRadians(
                to.getLongitude().doubleValue()
                        - from.getLongitude().doubleValue());

        double a =
                Math.pow(Math.sin(deltaLat / 2), 2)
                        + Math.cos(lat1)
                        * Math.cos(lat2)
                        * Math.pow(Math.sin(deltaLon / 2), 2);

        a = Math.max(0.0, Math.min(1.0, a));

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return EARTH_RADIUS_M * c;
    }

    // 유효 좌표만 추리기
    // points는 seq 오름차순으로 전달
    public static List<WalkPoint> validPoints(
            List<WalkPoint> points
    ) {
        List<WalkPoint> valid = new ArrayList<>();

        for (WalkPoint point : points) {

            // 정확도가 낮은 좌표 제외 (정확도 미전송은 허용)
            if (point.getAccuracyM() != null
                    && point.getAccuracyM()
                    .compareTo(MAX_ACCURACY_M) > 0) {
                continue;
            }

            WalkPoint previous = valid.isEmpty()
                    ? null
                    : valid.get(valid.size() - 1);

            // 같은 구간의 직전 유효 좌표 대비 튄 좌표 제외
            if (previous != null
                    && previous.getSegmentNo()
                    == point.getSegmentNo()
                    && isJump(previous, point)) {
                continue;
            }

            valid.add(point);
        }

        return valid;
    }

    // 전체 이동 거리
    // points는 seq 오름차순으로 전달
    public static BigDecimal totalDistanceM(
            List<WalkPoint> points
    ) {
        List<WalkPoint> valid = validPoints(points);

        double total = 0.0;

        for (int i = 1; i < valid.size(); i++) {

            WalkPoint previous = valid.get(i - 1);
            WalkPoint current = valid.get(i);

            // 서로 다른 구간 사이의 이동 거리는 제외
            if (previous.getSegmentNo()
                    != current.getSegmentNo()) {
                continue;
            }

            total += distanceBetween(previous, current);
        }

        return BigDecimal.valueOf(total)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // 현재 이동 속도(m/s)
    public static BigDecimal currentSpeedMps(
            WalkSession session,
            List<WalkPoint> points
    ) {
        if (session.getStatus() != WalkStatus.RUNNING) {
            return BigDecimal.ZERO;
        }

        List<WalkPoint> valid = validPoints(points);

        if (valid.size() < 2) {
            return BigDecimal.ZERO;
        }

        WalkPoint previous = valid.get(valid.size() - 2);
        WalkPoint current = valid.get(valid.size() - 1);

        if (previous.getSegmentNo()
                != current.getSegmentNo()
                || current.getSegmentNo()
                != session.getActiveSegmentNo()) {
            return BigDecimal.ZERO;
        }

        long elapsedMs = elapsedMs(previous, current);

        if (elapsedMs <= 0) {
            return BigDecimal.ZERO;
        }

        double speed = distanceBetween(previous, current)
                / (elapsedMs / 1000.0);

        return BigDecimal.valueOf(speed)
                .setScale(3, RoundingMode.HALF_UP);
    }

    // 직전 좌표 대비 비정상적으로 빠른 이동인지 확인
    private static boolean isJump(
            WalkPoint previous,
            WalkPoint current
    ) {
        long elapsedMs = elapsedMs(previous, current);

        if (elapsedMs <= 0) {
            return true;
        }

        double speed = distanceBetween(previous, current)
                / (elapsedMs / 1000.0);

        return speed >= MAX_SPEED_MPS;
    }

    private static long elapsedMs(
            WalkPoint previous,
            WalkPoint current
    ) {
        return Duration.between(
                previous.getRecordedAt(),
                current.getRecordedAt()
        ).toMillis();
    }
}
