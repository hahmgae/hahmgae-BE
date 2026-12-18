package com.hamgae.course.dto;

import com.hamgae.course.entity.CoursePoint;

import java.math.BigDecimal;
import java.util.List;

public record CourseRouteResponse(Long courseId, List<RoutePoint> points) {

    public record RoutePoint(int seq, int segmentNo, BigDecimal latitude, BigDecimal longitude) {}

    public static CourseRouteResponse from(Long courseId, List<CoursePoint> points) {
        return new CourseRouteResponse(courseId, points.stream()
                .map(p -> new RoutePoint(p.getId().getSeq(), p.getSegmentNo(),
                        p.getLatitude(), p.getLongitude()))
                .toList());
    }
}
