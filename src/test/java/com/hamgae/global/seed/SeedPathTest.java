package com.hamgae.global.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeedPathTest {

    private static Object[] stored(String lat, String lon) {
        return new Object[]{new BigDecimal(lat), new BigDecimal(lon)};
    }

    @Test
    void 좌표를_소수_6자리로_반올림한다() {
        assertThat(SeedPath.scale(37.12345678)).isEqualByComparingTo("37.123457");
    }

    @Test
    void 저장된_좌표와_같으면_같은_경로() {
        List<SeedCourse.Point> seed = List.of(
                new SeedCourse.Point(37.6890, 127.0462),
                new SeedCourse.Point(37.6903, 127.0458));
        List<Object[]> db = List.of(
                stored("37.689000", "127.046200"),
                stored("37.690300", "127.045800"));

        assertThat(SeedPath.samePath(seed, db)).isTrue();
    }

    @Test
    void 좌표가_하나라도_다르면_다른_경로() {
        List<SeedCourse.Point> seed = List.of(
                new SeedCourse.Point(37.6890, 127.0462),
                new SeedCourse.Point(37.6904, 127.0458));
        List<Object[]> db = List.of(
                stored("37.689000", "127.046200"),
                stored("37.690300", "127.045800"));

        assertThat(SeedPath.samePath(seed, db)).isFalse();
    }

    @Test
    void 좌표_개수가_다르면_다른_경로() {
        List<SeedCourse.Point> seed = List.of(
                new SeedCourse.Point(37.6890, 127.0462),
                new SeedCourse.Point(37.6903, 127.0458),
                new SeedCourse.Point(37.6911, 127.0467));
        List<Object[]> db = List.of(
                stored("37.689000", "127.046200"),
                stored("37.690300", "127.045800"));

        assertThat(SeedPath.samePath(seed, db)).isFalse();
    }
}
