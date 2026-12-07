package com.hamgae.recommendation.dto;

import com.hamgae.course.entity.Course;
import com.hamgae.recommendation.entity.WalkType;

import java.math.BigDecimal;

public record RecommendedCourseResponse(

        String walkTypeId,
        CourseItem course

) {
    public record CourseItem(
            String courseId,
            String name,
            long expectedDurationS,
            BigDecimal distanceM
    ) {}

    public static RecommendedCourseResponse of(
            WalkType walkType,
            Course course
    ) {
        return new RecommendedCourseResponse(
                walkType.getId().toString(),
                new CourseItem(
                        course.getId().toString(),
                        course.getName(),
                        course.getExpectedDurationS(),
                        course.getDistanceM()
                )
        );
    }
}
