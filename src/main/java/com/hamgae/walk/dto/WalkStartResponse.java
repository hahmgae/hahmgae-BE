package com.hamgae.walk.dto;

import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record WalkStartResponse(

        String walkId,
        WalkStatus status,
        int segmentNo,
        long activeDurationMs,
        BigDecimal currentSpeedMps,
        WalkMode mode,
        String dogName,
        Instant startedAt,
        BigDecimal distanceM,
        WalkDetailResponse.ProgressResponse progress

) {
    public static WalkStartResponse from(
            WalkSession session,
            WalkDetailResponse.ProgressResponse progress
    ) {
        return new WalkStartResponse(
                session.getId().toString(),
                session.getStatus(),
                session.getActiveSegmentNo(),
                session.getActiveDurationMs(),
                BigDecimal.ZERO,
                session.getMode(),
                session.getDogNameSnapshot(),
                session.getStartedAt(),
                session.getDistanceM(),
                progress
        );
    }
}