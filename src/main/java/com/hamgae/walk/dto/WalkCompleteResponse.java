package com.hamgae.walk.dto;

import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record WalkCompleteResponse(

        String walkId,
        WalkStatus status,
        int segmentNo,
        long activeDurationMs,
        BigDecimal currentSpeedMps,
        Instant endedAt,
        BigDecimal distanceM,
        BigDecimal avgSpeedMps,
        String name,
        String courseId

) {
    public static WalkCompleteResponse from(
            WalkSession session
    ) {
        return new WalkCompleteResponse(
                session.getId().toString(),
                session.getStatus(),
                session.getActiveSegmentNo(),
                session.getActiveDurationMs(),
                BigDecimal.ZERO,
                session.getEndedAt(),
                session.getDistanceM(),
                session.getAvgSpeedMps(),
                session.getName(),
                null
        );
    }
}