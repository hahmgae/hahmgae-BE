package com.hamgae.course.service;

import com.hamgae.course.dto.StartPointResponse;
import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.course.repository.CoursePointRepository;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.global.util.GeoDistance;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseStartPointService {

    // 시작점 도착 판정 반경(m) - 기능 명세서 20m
    static final double ARRIVAL_RADIUS_M = 20.0;

    private final CourseRepository courseRepository;
    private final CoursePointRepository coursePointRepository;

    // 현재 위치에서 코스 시작점까지 거리·시간과 도착 여부
    public StartPointResponse estimate(
            Long memberId,
            Long courseId,
            double latitude,
            double longitude
    ) {
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {
            throw new CustomException(ErrorCode.INVALID_REQUEST);
        }

        // 공개 코스이거나 본인 코스만
        Course course = courseRepository.findById(courseId)
                .filter(c -> c.getVisibility() == CourseVisibility.PUBLIC
                        || c.getAuthorId().equals(memberId))
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));

        // 저장된 좌표 중 seq가 가장 작은 지점
        CoursePoint start = coursePointRepository
                .findFirstById_CourseIdOrderById_SeqAsc(courseId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.COURSE_START_POINT_NOT_FOUND));

        double straightM = GeoDistance.meters(
                latitude,
                longitude,
                start.getLatitude().doubleValue(),
                start.getLongitude().doubleValue()
        );

        return new StartPointResponse(
                course.getId().toString(),
                new StartPointResponse.Point(
                        start.getLatitude(),
                        start.getLongitude()
                ),
                (int) Math.round(straightM),
                WalkingTimeEstimator.seconds(straightM),
                isArrived(straightM)
        );
    }

    // 표시용 거리로 반올림하기 전에 판정한다.
    static boolean isArrived(double distanceM) {
        return distanceM <= ARRIVAL_RADIUS_M;
    }
}
