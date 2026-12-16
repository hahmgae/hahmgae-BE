package com.hamgae.recommendation.dto;

import com.hamgae.recommendation.entity.WalkType;

import java.math.BigDecimal;
import java.util.List;

public record WalkTypeListResponse(

        List<Item> items

) {
    public record Item(
            String walkTypeId,
            String code,
            String name,
            String description,
            Long expectedDurationS,
            BigDecimal expectedDistanceM,
            boolean available,
            RecommendedCourseResponse.CourseItem recommendedCourse
    ) {
        public static Item from(WalkType walkType, RecommendedCourseResponse.CourseItem course) {
            return new Item(
                    walkType.getId().toString(),
                    walkType.getCode(),
                    walkType.getName(),
                    walkType.getDescription(),
                    course == null ? null : course.expectedDurationS(),
                    course == null ? null : course.distanceM(),
                    walkType.isAvailable(),
                    course
            );
        }
    }
}
