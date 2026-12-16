package com.hamgae.course.service;

import com.hamgae.course.dto.CourseRouteResponse;
import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.repository.CoursePointRepository;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseRouteService {

    private final CourseRepository courses;
    private final CoursePointRepository points;

    public Course accessibleCourse(Long memberId, Long courseId) {
        return courses.findById(courseId)
                .filter(course -> course.isAccessibleBy(memberId))
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));
    }

    public CourseRouteResponse route(Long memberId, Long courseId) {
        accessibleCourse(memberId, courseId);
        List<CoursePoint> path = points.findAllById_CourseIdOrderById_SeqAsc(courseId);
        if (path.isEmpty()) {
            throw new CustomException(ErrorCode.COURSE_START_POINT_NOT_FOUND);
        }
        return CourseRouteResponse.from(courseId, path);
    }
}
