package com.hamgae.global.seed;

import java.math.BigDecimal;
import java.util.List;

/**
 * geojson 한 줄(LineString)을 코스로 바꾼 결과
 *
 * @param points 경로 좌표 (위도, 경도 순서로 변환 완료)
 */
public record SeedCourse(
        String name,
        String walkTypeCode,
        BigDecimal distanceM,
        long durationS,
        List<Point> points
) {

    public record Point(double latitude, double longitude) {
    }
}
