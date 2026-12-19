package com.hamgae.recommendation.dto;

import com.hamgae.recommendation.entity.WalkType;

import java.math.BigDecimal;
import java.util.List;

public record WalkTypeListResponse(

        List<Item> items

) {
    public record Item(
            Long walkTypeId,
            String code,
            String name,
            String description,
            Long expectedDurationS,
            BigDecimal expectedDistanceM,
            boolean available,
            RecommendedCourseResponse.CourseItem recommendedCourse,
            boolean hasOtherCourse
    ) {
        public static Item from(WalkType walkType, RecommendedCourseResponse recommendation) {
            var course = recommendation == null ? null : recommendation.course();
            return new Item(
                    walkType.getId(),
                    walkType.getCode(),
                    walkType.getName(),
                    walkType.getDescription(),
                    course == null ? null : course.expectedDurationS(),
                    course == null ? null : course.distanceM(),
                    walkType.isAvailable(),
                    course,
                    recommendation != null && recommendation.hasOtherCourse()
            );
        }
    }
}
