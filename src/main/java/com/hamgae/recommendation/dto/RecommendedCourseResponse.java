package com.hamgae.recommendation.dto;

import com.hamgae.course.entity.Course;
import com.hamgae.recommendation.entity.WalkType;

import java.math.BigDecimal;

public record RecommendedCourseResponse(

        Long walkTypeId,
        CourseItem course,
        boolean hasOtherCourse

) {
    public record CourseItem(
            Long courseId,
            String name,
            long expectedDurationS,
            BigDecimal distanceM
    ) {}

    public static RecommendedCourseResponse of(
            WalkType walkType,
            Course course,
            boolean hasOtherCourse
    ) {
        return new RecommendedCourseResponse(
                walkType.getId(),
                new CourseItem(
                        course.getId(),
                        course.getName(),
                        course.getExpectedDurationS(),
                        course.getDistanceM()
                ),
                hasOtherCourse
        );
    }
}
