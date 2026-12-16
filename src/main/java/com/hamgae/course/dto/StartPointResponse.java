package com.hamgae.course.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record StartPointResponse(
        String courseId,
        Point startPoint,
        @Schema(description = "시작점까지 직선거리(m), 정수 반올림")
        int distanceM,
        @Schema(description = "직선거리 기반 예상 도보 시간(초), 올림")
        int walkingDurationS,
        @Schema(description = "반올림 전 직선거리가 20m 이하면 true")
        boolean arrived
) {
    @Schema(name = "CourseStartPointCoordinates")
    public record Point(
            BigDecimal latitude,
            BigDecimal longitude
    ) {}
}
