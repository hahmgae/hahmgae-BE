package com.hamgae.walk.dto;

import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record WalkStateResponse(

        String walkId,
        WalkStatus status,
        int segmentNo,
        long activeDurationMs,
        BigDecimal currentSpeedMps

) {
    public static WalkStateResponse from(
            WalkSession session,
            Instant now
    ) {
        return new WalkStateResponse(
                session.getId().toString(),
                session.getStatus(),
                session.getActiveSegmentNo(),
                session.activeDurationAt(now),
                BigDecimal.ZERO
        );
    }
}