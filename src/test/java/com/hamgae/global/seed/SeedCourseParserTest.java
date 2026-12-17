package com.hamgae.global.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class SeedCourseParserTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    private static InputStream json(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void geojson_좌표를_위도_경도_순서로_바꾸고_거리를_계산한다() {
        // 위도 0.001도 ≈ 111m
        String geoJson = """
                {"type":"FeatureCollection","features":[{"type":"Feature","id":"abc",
                  "properties":{"name":"테스트 코스","walkType":"EASY","stroke":"#555"},
                  "geometry":{"type":"LineString","coordinates":[[127.0,37.000],[127.0,37.001]]}}]}
                """;

        List<SeedCourse> courses = SeedCourseParser.parse(objectMapper, json(geoJson));

        SeedCourse course = courses.getFirst();
        assertThat(course.name()).isEqualTo("테스트 코스");
        assertThat(course.walkTypeCode()).isEqualTo("EASY");
        assertThat(course.points().getFirst().latitude()).isEqualTo(37.000);
        assertThat(course.points().getFirst().longitude()).isEqualTo(127.0);
        assertThat(course.distanceM().doubleValue()).isBetween(110.0, 112.5);
        // 시속 3km → 약 133초
        assertThat(course.durationS()).isBetween(130L, 136L);
    }

    @Test
    void durationMin이_있으면_그_값을_쓴다() {
        String geoJson = """
                {"type":"FeatureCollection","features":[{"type":"Feature",
                  "properties":{"name":"코스","walkType":"SNIFF","durationMin":25},
                  "geometry":{"type":"LineString","coordinates":[[127.0,37.0],[127.0,37.001]]}}]}
                """;

        assertThat(SeedCourseParser.parse(objectMapper, json(geoJson)).getFirst().durationS())
                .isEqualTo(25 * 60L);
    }

    @Test
    void LineString이_아니면_예외() {
        String geoJson = """
                {"type":"FeatureCollection","features":[{"type":"Feature",
                  "properties":{"name":"점 하나","walkType":"EASY"},
                  "geometry":{"type":"Point","coordinates":[127.0,37.0]}}]}
                """;

        assertThatThrownBy(() -> SeedCourseParser.parse(objectMapper, json(geoJson)))
                .isInstanceOf(Exception.class);
    }

    @Test
    void 프로젝트에_들어있는_시드_파일은_모두_읽힌다() throws Exception {
        for (String file : List.of("changpowon-loop", "jungnangcheon-bank", "dobongsan-station")) {
            try (InputStream in = getClass().getResourceAsStream("/seed/courses/" + file + ".geojson")) {
                SeedCourse course = SeedCourseParser.parse(objectMapper, in).getFirst();

                assertThat(course.points()).hasSizeGreaterThanOrEqualTo(2);
                // 도봉구 근처 좌표인지 (위도·경도 순서가 뒤바뀌지 않았는지)
                assertThat(course.points().getFirst().latitude()).isBetween(37.6, 37.8);
                assertThat(course.distanceM().doubleValue()).isPositive();
            }
        }
    }
}
