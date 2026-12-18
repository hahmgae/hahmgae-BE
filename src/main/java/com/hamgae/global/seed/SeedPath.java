package com.hamgae.global.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 시드 코스 경로 좌표 변환·비교 (DB 컬럼이 decimal(9,6)이라 소수 6자리 기준)
 */
final class SeedPath {

    static final int SINGLE_SEGMENT = 1;
    private static final int COORDINATE_SCALE = 6;

    private SeedPath() {
    }

    static BigDecimal scale(double coordinate) {
        return BigDecimal.valueOf(coordinate).setScale(COORDINATE_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * geojson 좌표와 DB에 저장된 좌표(위도, 경도 순서, seq 오름차순)가 같은지
     */
    static boolean samePath(List<SeedCourse.Point> seedPoints, List<Object[]> storedLatLon) {
        if (seedPoints.size() != storedLatLon.size()) {
            return false;
        }
        for (int i = 0; i < seedPoints.size(); i++) {
            SeedCourse.Point seed = seedPoints.get(i);
            Object[] stored = storedLatLon.get(i);
            if (scale(seed.latitude()).compareTo((BigDecimal) stored[0]) != 0
                    || scale(seed.longitude()).compareTo((BigDecimal) stored[1]) != 0) {
                return false;
            }
        }
        return true;
    }
}
