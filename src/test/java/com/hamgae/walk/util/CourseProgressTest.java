package com.hamgae.walk.util;

import com.hamgae.course.entity.CoursePoint;
import com.hamgae.walk.entity.WalkPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class CourseProgressTest {

    private static final Instant T0 = Instant.parse("2026-12-09T01:00:00Z");

    // 위도 0.0001도 ≈ 11.1m
    private static final double STEP = 0.0001;

    // 북쪽으로 일직선인 코스 (점 n개, 약 11.1m 간격)
    private List<CoursePoint> straightCourse(int n) {
        List<CoursePoint> points = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            points.add(CoursePoint.create(
                    1L, i, 1,
                    BigDecimal.valueOf(37.650000 + STEP * i),
                    new BigDecimal("127.016000")
            ));
        }
        return points;
    }

    private WalkPoint walk(int seq, double latitude) {
        return WalkPoint.create(
                1L, seq, 1, T0.plusSeconds(seq * 10L),
                BigDecimal.valueOf(latitude),
                new BigDecimal("127.016000"),
                BigDecimal.valueOf(5)
        );
    }

    @Test
    @DisplayName("아직 코스 위에 오지 않았으면 남은 거리는 코스 전체 길이")
    void notMatched_returnsTotal() {
        List<CoursePoint> course = straightCourse(11);

        BigDecimal remaining = CourseProgress.calculate(
                course,
                List.of(walk(0, 37.640000)) // 약 1.1km 남쪽
        ).remainingDistanceM();

        assertThat(remaining)
                .isEqualByComparingTo(CourseProgress.totalDistanceM(course));
    }

    @Test
    @DisplayName("코스 중간까지 오면 남은 거리가 그만큼 줄어든다")
    void halfway() {
        List<CoursePoint> course = straightCourse(11); // 약 111m

        BigDecimal remaining = CourseProgress.calculate(
                course,
                List.of(
                        walk(0, 37.650000),
                        walk(1, 37.650250),
                        walk(2, 37.650500) // 5번 점
                )
        ).remainingDistanceM();

        assertThat(remaining.doubleValue()).isCloseTo(55.6, within(1.0));
    }

    @Test
    @DisplayName("끝까지 걸으면 남은 거리는 0")
    void finished() {
        List<CoursePoint> course = straightCourse(11);

        BigDecimal remaining = CourseProgress.calculate(
                course,
                List.of(
                        walk(0, 37.650000),
                        walk(1, 37.650500),
                        walk(2, 37.651000)
                )
        ).remainingDistanceM();

        assertThat(remaining).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("첫 GPS가 10m 앞이어도 시작점으로 돌아와 100m를 걸으면 완주한다")
    void returnToStartAfterInitialOffset() {
        var path = straightCourse(10); // 약 100m
        var ahead = walk(0, 37.650090);
        var start = walk(1, 37.650000);
        var halfway = walk(2, 37.650450);
        var end = walk(3, 37.650900);

        var dense = new ArrayList<>(path);
        dense.add(1, CoursePoint.create(1L, 10, 1, BigDecimal.valueOf(37.650045), BigDecimal.valueOf(127.016)));
        for (var course : List.of(path, dense, List.of(path.getFirst(), path.getLast()))) {
            assertThat(CourseProgress.calculate(course, List.of(ahead)).progressPercent()).isZero();
            assertThat(CourseProgress.calculate(course, List.of(ahead, start)).progressPercent()).isZero();
            assertThat(CourseProgress.calculate(course, List.of(ahead, start, halfway)).progressPercent())
                    .isEqualByComparingTo("50");
            var result = CourseProgress.calculate(course, List.of(ahead, start, halfway, end));
            assertThat(result.progressPercent()).isEqualByComparingTo("100");
            assertThat(result.remainingDistanceM()).isZero();
        }
    }

    @Test
    @DisplayName("11m에서 22m까지 걷고 시작점으로 복귀한 뒤 전체 111m를 걸으면 완주한다")
    void returnToStartAfterPartialProgress() {
        var path = straightCourse(11);
        var points = new ArrayList<>(List.of(walk(0, 37.6501), walk(1, 37.6502), walk(2, 37.65)));
        assertThat(CourseProgress.calculate(path, points).progressPercent()).isEqualByComparingTo("10");
        for (int i = 1; i <= 10; i++) {
            points.add(walk(i + 2, 37.65 + STEP * i));
            assertThat(CourseProgress.calculate(path, points).progressPercent())
                    .isEqualByComparingTo(BigDecimal.valueOf(i * 10));
        }
        assertThat(CourseProgress.calculate(path, points).remainingDistanceM()).isZero();
    }

    @Test
    @DisplayName("같은 길을 30m 이상 되돌아가도 경로 위에 있고 이전 진행률을 유지한다")
    void reverseOnEarlierEdges() {
        var path = straightCourse(11);
        var points = new ArrayList<>(List.of(walk(0, 37.65), walk(1, 37.6507)));
        for (int i = 6; i >= 0; i--) {
            points.add(walk(points.size(), 37.65 + STEP * i));
            var result = CourseProgress.calculate(path, points);
            assertThat(result.matchStatus()).isEqualTo("ON_ROUTE");
            assertThat(result.progressPercent()).isEqualByComparingTo("70");
        }
        points.add(walk(points.size(), 37.651));
        assertThat(CourseProgress.calculate(path, points).progressPercent()).isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("뒤로 돌아가도 진행 지점은 앞으로만 간다")
    void neverGoesBack() {
        List<CoursePoint> course = straightCourse(11);

        BigDecimal remaining = CourseProgress.calculate(
                course,
                List.of(
                        walk(0, 37.650000),
                        walk(1, 37.650500),
                        walk(2, 37.650100) // 다시 시작점 근처로
                )
        ).remainingDistanceM();

        assertThat(remaining.doubleValue()).isCloseTo(55.6, within(1.0));
    }

    @Test
    @DisplayName("한 바퀴 코스에서 시작점에 있을 때 끝 지점으로 잡히지 않는다")
    void loopCourse_startNotMatchedAsEnd() {
        // 북쪽으로 40개 갔다가 같은 길로 돌아오는 코스 (시작점 = 끝점)
        List<CoursePoint> course = new ArrayList<>();
        int seq = 0;
        for (int i = 0; i <= 40; i++) {
            course.add(CoursePoint.create(1L, seq++, 1,
                    BigDecimal.valueOf(37.650000 + STEP * i),
                    new BigDecimal("127.016000")));
        }
        for (int i = 39; i >= 0; i--) {
            course.add(CoursePoint.create(1L, seq++, 1,
                    BigDecimal.valueOf(37.650000 + STEP * i),
                    new BigDecimal("127.016000")));
        }

        BigDecimal remaining = CourseProgress.calculate(
                course,
                List.of(walk(0, 37.650000))
        ).remainingDistanceM();

        assertThat(remaining)
                .isEqualByComparingTo(CourseProgress.totalDistanceM(course));
    }
    @Test
    @DisplayName("좌표가 드문 코스에서도 선분 중간의 진행률을 구한다")
    void projection() {
        List<CoursePoint> path = straightCourse(11);
        var result = CourseProgress.calculate(List.of(path.getFirst(), path.getLast()),
                List.of(walk(0, 37.65), walk(1, 37.6505)));
        assertThat(result.progressPercent()).isEqualByComparingTo("50");
        assertThat(result.matchStatus()).isEqualTo("ON_ROUTE");
    }

    @Test
    @DisplayName("이탈 중에는 진행을 유지하고 복귀하면 다시 계산한다")
    void rejoin() {
        var path = straightCourse(11);
        var start = walk(0, 37.65);
        var halfway = walk(1, 37.6505);
        var away = walk(2, 37.652);
        var result = CourseProgress.calculate(path, List.of(start, halfway, away));
        assertThat(result.matchStatus()).isEqualTo("OFF_ROUTE");
        assertThat(result.progressPercent()).isEqualByComparingTo("50");
        var back = CourseProgress.calculate(path, List.of(start, halfway, away, walk(3, 37.6507)));
        assertThat(back.matchStatus()).isEqualTo("ON_ROUTE");
        assertThat(back.progressPercent()).isEqualByComparingTo("70");
    }

    @Test
    @DisplayName("서로 다른 구간 사이의 빈 공간은 경로에 포함하지 않는다")
    void segmentGap() {
        var path = straightCourse(2);
        for (int i = 0; i < 2; i++) {
            path.add(CoursePoint.create(1L, i + 2, 2, BigDecimal.valueOf(37.652 + i * STEP),
                    BigDecimal.valueOf(127.016)));
        }
        assertThat(CourseProgress.totalDistanceM(path).doubleValue()).isCloseTo(22.24, within(0.1));
        var result = CourseProgress.calculate(path, List.of(walk(0, 37.651)));
        assertThat(result.matchStatus()).isEqualTo("OFF_ROUTE");
    }

    @Test
    @DisplayName("짧은 왕복 코스는 출발과 복귀를 구분한다")
    void shortLoop() {
        var path = straightCourse(2);
        path.add(CoursePoint.create(1L, 2, 1, BigDecimal.valueOf(37.65), BigDecimal.valueOf(127.016)));
        var start = walk(0, 37.65);
        assertThat(CourseProgress.calculate(path, List.of(start)).progressPercent()).isZero();
        assertThat(CourseProgress.calculate(path,
                List.of(start, walk(1, 37.6501), walk(2, 37.65))).progressPercent())
                .isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("출발점에 가까운 종점 좌표가 반복되어도 짧은 코스를 완주하지 않는다")
    void noisyLoopStart() {
        var path = straightCourse(2);
        path.add(CoursePoint.create(1L, 2, 1, BigDecimal.valueOf(37.65), BigDecimal.valueOf(127.01602)));
        var nearEnd = WalkPoint.create(1L, 1, 1, T0, BigDecimal.valueOf(37.65),
                BigDecimal.valueOf(127.01602), BigDecimal.valueOf(5));
        var result = CourseProgress.calculate(path, List.of(nearEnd, nearEnd));
        assertThat(result.progressPercent()).isZero();
    }

    @Test
    @DisplayName("첫 좌표가 종점이거나 같은 좌표가 반복되어도 진행하지 않는다")
    void firstPointAtEnd() {
        var path = straightCourse(11);
        var first = walk(0, 37.651);
        assertThat(CourseProgress.calculate(path, List.of(first)).progressPercent()).isZero();
        assertThat(CourseProgress.calculate(path, List.of(first, walk(1, 37.651)))
                .progressPercent()).isZero();
    }

    @Test
    @DisplayName("정지 중 건너뛴 거리는 재개 후 이동해도 더하지 않는다")
    void resumeAwayFromPause() {
        var path = straightCourse(11);
        var points = new ArrayList<>(List.of(walk(0, 37.65), walk(1, 37.6502)));
        for (int i = 0; i < 2; i++) {
            points.add(WalkPoint.create(1L, i + 2, 2, T0.plusSeconds(30 + i * 10L),
                    BigDecimal.valueOf(37.6508 + i * STEP), BigDecimal.valueOf(127.016), BigDecimal.ONE));
            assertThat(CourseProgress.calculate(path, points).progressPercent())
                    .isEqualByComparingTo(BigDecimal.valueOf(20 + i * 10));
        }
    }
}
