package com.hamgae.walk.dto;

import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.entity.WalkPoint;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;
import com.hamgae.walk.util.GpsMetrics;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record WalkDetailResponse(

        String walkId,
        WalkStatus status,
        int segmentNo,
        long activeDurationMs,
        BigDecimal currentSpeedMps,
        WalkMode mode,
        String dogName,
        String name,
        String courseId,
        Instant startedAt,
        Instant endedAt,
        BigDecimal distanceM,
        BigDecimal avgSpeedMps,
        String followedCourseId,
        List<PointResponse> points,
        ProgressResponse progress

) {

    public record PointResponse(
            Integer seq,
            int segmentNo,
            Instant recordedAt,
            BigDecimal latitude,
            BigDecimal longitude,
            BigDecimal accuracyM
    ) {
        public static PointResponse from(WalkPoint point) {
            return new PointResponse(
                    point.getId().getSeq(),
                    point.getSegmentNo(),
                    point.getRecordedAt(),
                    point.getLatitude(),
                    point.getLongitude(),
                    point.getAccuracyM()
            );
        }
    }

    public record ProgressResponse(
            String followedCourseId,
            BigDecimal remainingDistanceM,
            @Schema(description = "경로 일치 상태", allowableValues = {"ON_ROUTE", "OFF_ROUTE"})
            String matchStatus,
            @Schema(description = "코스 진행률(0~100%)")
            BigDecimal progressPercent
    ) {}

    public static WalkDetailResponse from(
            WalkSession session,
            List<WalkPoint> points,
            Long courseId,
            ProgressResponse progress,
            Instant now
    ) {
        return new WalkDetailResponse(
                session.getId().toString(),
                session.getStatus(),
                session.getActiveSegmentNo(),
                session.activeDurationAt(now),
                GpsMetrics.currentSpeedMps(session, points),
                session.getMode(),
                session.getDogNameSnapshot(),
                session.getName(),
                courseId == null
                        ? null
                        : courseId.toString(),
                session.getStartedAt(),
                session.getEndedAt(),
                session.getDistanceM(),
                session.getAvgSpeedMps(),
                session.getFollowedCourseId() == null
                        ? null
                        : session.getFollowedCourseId().toString(),
                // 오차가 크거나 튄 좌표는 경로에서 제외
                GpsMetrics.validPoints(points).stream()
                        .map(PointResponse::from)
                        .toList(),
                progress
        );
    }
}