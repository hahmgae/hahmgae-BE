package com.hamgae.walk.service;

import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.repository.CoursePointRepository;
import com.hamgae.course.service.CourseStartPointService;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.global.util.GeoDistance;
import com.hamgae.walk.dto.WalkDetailResponse.ProgressResponse;
import com.hamgae.walk.dto.WalkStartRequest.Position;
import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.entity.WalkPoint;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.util.CourseProgress;
import com.hamgae.walk.util.GpsMetrics;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseProgressService {

    private final CoursePointRepository coursePointRepository;

    public ProgressResponse start(Long courseId, Position position) {
        List<CoursePoint> path = path(courseId);
        CoursePoint first = path.getFirst();
        double distance = GeoDistance.meters(
                position.latitude(), position.longitude(),
                first.getLatitude().doubleValue(), first.getLongitude().doubleValue());
        if (!CourseStartPointService.isArrived(distance)) {
            throw new CustomException(ErrorCode.COURSE_START_POINT_TOO_FAR);
        }
        ProgressResponse initial = CourseProgress.calculate(path, List.of());
        if (initial.remainingDistanceM().signum() == 0) {
            throw new CustomException(ErrorCode.UNPROCESSABLE);
        }
        return initial;
    }

    public ProgressResponse progress(WalkSession session, List<WalkPoint> points) {
        if (session.getMode() != WalkMode.COURSE_GUIDED) {
            return null;
        }
        return CourseProgress.calculate(path(session.getFollowedCourseId()),
                GpsMetrics.validPoints(points));
    }

    private List<CoursePoint> path(Long courseId) {
        List<CoursePoint> points = coursePointRepository
                .findAllById_CourseIdOrderById_SeqAsc(courseId);
        if (points.isEmpty()) {
            throw new CustomException(ErrorCode.COURSE_START_POINT_NOT_FOUND);
        }
        return points;
    }
}
