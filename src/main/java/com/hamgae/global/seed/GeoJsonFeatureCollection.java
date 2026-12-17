package com.hamgae.global.seed;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * geojson.io에서 내보낸 파일 형식 (FeatureCollection)
 * 필요한 필드만 읽고 나머지(id, stroke 색상 등)는 무시합니다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeoJsonFeatureCollection(
        String type,
        List<Feature> features
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Feature(
            Properties properties,
            Geometry geometry
    ) {
    }

    /**
     * @param name        코스 이름
     * @param walkType    산책 유형 코드 (SNIFF, EASY, COMFORT)
     * @param durationMin 예상 산책 시간(분). 없으면 거리로 계산
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Properties(
            String name,
            String walkType,
            Integer durationMin
    ) {
    }

    /**
     * @param coordinates GeoJSON 규칙상 [경도, 위도] 순서
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Geometry(
            String type,
            List<List<Double>> coordinates
    ) {
    }
}
