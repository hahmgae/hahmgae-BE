package com.hamgae.walk.util;

import com.hamgae.course.entity.CoursePoint;
import com.hamgae.global.util.GeoDistance;
import com.hamgae.walk.dto.WalkDetailResponse.ProgressResponse;
import com.hamgae.walk.entity.WalkPoint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

// 코스 따라 걷기 남은 거리 계산
// 산책 좌표를 순서대로 보면서 코스 경로의 진행 지점을 앞으로만 옮기고,
// 남은 거리 = 코스 전체 길이 - 진행 지점까지의 코스 길이
public final class CourseProgress {

    private static final double MATCH_RADIUS_M = 30.0;

    private CourseProgress() {}

    // 같은 GPS 기록을 다시 읽어도 결과가 같도록 seq 순으로 유효 좌표를 재생한다.
    public static ProgressResponse calculate(List<CoursePoint> path, List<WalkPoint> valid) {
        double[] cumulative = cumulativeDistances(path);
        double total = cumulative[cumulative.length - 1];
        double progress = 0;
        double travelled = 0;
        double matchedOffset = 0;
        boolean loop = distance(path.getFirst(), path.getLast()) < total / 2;
        int edge = 1;
        boolean onRoute = true;
        WalkPoint previous = null;
        WalkPoint lastMatch = null;

        for (WalkPoint point : valid) {
            // 각 구간의 첫 좌표는 위치만 맞춘다. 정지 중 건너뛴 거리는 이후에도 더하지 않는다.
            boolean first = previous == null || point.getSegmentNo() != previous.getSegmentNo();
            if (first) {
                lastMatch = point;
            } else {
                travelled += GpsMetrics.distanceBetween(previous, point);
            }
            previous = point;

            double moved = GpsMetrics.distanceBetween(lastMatch, point);
            double limit = first ? total : matchedOffset + moved + MATCH_RADIUS_M;
            // 종점이 출발점과 가까울 때 정지 중 반복 측정만으로 완주하지 않게 한다.
            if (loop && travelled < total / 2) {
                limit = Math.min(limit, total / 2);
            }

            // 첫 구간의 최초 GPS로 건너뛴 거리만 시작점 복귀 시 보정한다.
            boolean checkStart = point.getSegmentNo() == valid.getFirst().getSegmentNo()
                    && (progress == 0 || (!loop && matchedOffset > progress));
            double candidate = nearestOffset(path, cumulative, checkStart ? 1 : edge, limit, point);
            if (checkStart && candidate == 0) {
                // 이미 걸은 구간은 다시 걸어도 중복 집계하지 않는다.
                matchedOffset = progress;
                edge = 1;
            }
            // 이전 선분은 역방향 이동의 경로 판정에만 사용한다.
            onRoute = candidate >= 0 || (!checkStart && edge > 1
                    && nearestOffset(path, cumulative, 1, cumulative[edge - 1], point) >= 0);
            if (candidate >= 0) {
                if (!first && candidate > matchedOffset) {
                    progress += candidate - matchedOffset;
                }
                matchedOffset = Math.max(matchedOffset, candidate);
                lastMatch = point;
                while (edge < path.size() - 1 && cumulative[edge] <= matchedOffset
                        && (cumulative[edge] > cumulative[edge - 1] || cumulative[edge] < matchedOffset)) {
                    edge++;
                }
            }
        }

        return new ProgressResponse(path.getFirst().getId().getCourseId(),
                rounded(Math.max(0, total - progress)), onRoute ? "ON_ROUTE" : "OFF_ROUTE",
                rounded(total == 0 ? 0 : progress * 100 / total));
    }

    // 경로에서 가장 가까운 선분 위의 누적 거리. 이탈 시 -1, 동률이면 앞쪽을 선택한다.
    private static double nearestOffset(List<CoursePoint> path, double[] cumulative,
                                        int edge, double limit, WalkPoint point) {
        double nearest = Double.POSITIVE_INFINITY;
        double candidate = -1;
        for (int i = edge; i < path.size() && cumulative[i - 1] <= limit; i++) {
            double length = cumulative[i] - cumulative[i - 1];
            double from = distance(path.get(i - 1), point);
            // 구간이 바뀌면 이전 구간 끝점만 검사하고 두 구간 사이를 잇지 않는다.
            double along = 0;
            double gap = from;
            if (length > 0) {
                double to = distance(path.get(i), point);
                // 삼각형의 세 변으로 현재 위치를 선분에 투영한다.
                along = Math.clamp((from * from + length * length - to * to)
                        / (2 * length), 0, length);
                gap = along == length ? to : Math.sqrt(Math.max(0, from * from - along * along));
            }
            double offset = cumulative[i - 1] + along;
            if (offset <= limit && gap <= MATCH_RADIUS_M && gap < nearest) {
                nearest = gap;
                candidate = offset;
            }
        }
        return candidate;
    }

    private static BigDecimal rounded(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    // 코스 전체 길이(m)
    public static BigDecimal totalDistanceM(List<CoursePoint> coursePoints) {
        if (coursePoints.isEmpty()) {
            return BigDecimal.ZERO.setScale(2);
        }

        double[] cumulative = cumulativeDistances(coursePoints);

        return rounded(cumulative[cumulative.length - 1]);
    }

    // 각 코스 점까지의 누적 거리 (구간 경계는 잇지 않음)
    private static double[] cumulativeDistances(List<CoursePoint> points) {
        double[] cumulative = new double[points.size()];

        for (int i = 1; i < points.size(); i++) {
            CoursePoint previous = points.get(i - 1);
            CoursePoint current = points.get(i);

            double step = previous.getSegmentNo() == current.getSegmentNo()
                    ? distance(previous, current)
                    : 0.0;

            cumulative[i] = cumulative[i - 1] + step;
        }

        return cumulative;
    }

    private static double distance(CoursePoint from, CoursePoint to) {
        return GeoDistance.meters(from.getLatitude().doubleValue(), from.getLongitude().doubleValue(),
                to.getLatitude().doubleValue(), to.getLongitude().doubleValue());
    }

    private static double distance(CoursePoint coursePoint, WalkPoint walkPoint) {
        return GeoDistance.meters(
                coursePoint.getLatitude().doubleValue(),
                coursePoint.getLongitude().doubleValue(),
                walkPoint.getLatitude().doubleValue(),
                walkPoint.getLongitude().doubleValue()
        );
    }
}
