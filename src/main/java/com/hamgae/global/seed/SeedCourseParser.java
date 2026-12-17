package com.hamgae.global.seed;

import com.hamgae.global.util.GeoDistance;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import tools.jackson.databind.ObjectMapper;

/**
 * geojson.io 파일 → SeedCourse 변환
 * - Feature 하나 = 코스 하나 (LineString만 지원)
 * - 거리: 좌표 사이 하버사인 거리 합
 * - 시간: properties.durationMin이 없으면 반려견 산책 속도(시속 3km)로 계산
 */
public final class SeedCourseParser {

    static final double DOG_WALK_SPEED_MPS = 3000.0 / 3600.0;

    private SeedCourseParser() {
    }

    public static List<SeedCourse> parse(ObjectMapper objectMapper, InputStream geoJson) {
        GeoJsonFeatureCollection collection =
                objectMapper.readValue(geoJson, GeoJsonFeatureCollection.class);

        if (collection.features() == null) {
            throw new IllegalArgumentException("features가 없는 geojson입니다.");
        }

        return collection.features().stream()
                .map(SeedCourseParser::toSeedCourse)
                .toList();
    }

    private static SeedCourse toSeedCourse(GeoJsonFeatureCollection.Feature feature) {
        var properties = feature.properties();
        var geometry = feature.geometry();

        if (properties == null || isBlank(properties.name()) || isBlank(properties.walkType())) {
            throw new IllegalArgumentException("코스마다 properties.name, properties.walkType이 필요합니다.");
        }
        if (geometry == null || !"LineString".equals(geometry.type())
                || geometry.coordinates() == null || geometry.coordinates().size() < 2) {
            throw new IllegalArgumentException(
                    "'" + properties.name() + "' 코스는 좌표 2개 이상인 LineString이어야 합니다.");
        }

        // GeoJSON은 [경도, 위도] 순서
        List<SeedCourse.Point> points = geometry.coordinates().stream()
                .map(lonLat -> new SeedCourse.Point(lonLat.get(1), lonLat.get(0)))
                .toList();

        double distance = 0;
        for (int i = 1; i < points.size(); i++) {
            SeedCourse.Point from = points.get(i - 1);
            SeedCourse.Point to = points.get(i);
            distance += GeoDistance.meters(from.latitude(), from.longitude(), to.latitude(), to.longitude());
        }

        long durationS = properties.durationMin() != null
                ? properties.durationMin() * 60L
                : Math.round(distance / DOG_WALK_SPEED_MPS);

        return new SeedCourse(
                properties.name().strip(),
                properties.walkType().strip(),
                BigDecimal.valueOf(distance).setScale(2, RoundingMode.HALF_UP),
                durationS,
                points
        );
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
