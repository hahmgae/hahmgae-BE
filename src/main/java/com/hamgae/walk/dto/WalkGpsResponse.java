package com.hamgae.walk.dto;

import com.hamgae.walk.entity.WalkStatus;

import java.math.BigDecimal;

public record WalkGpsResponse(

        Long walkId,
        WalkStatus status,
        int segmentNo,
        long activeDurationMs,
        BigDecimal currentSpeedMps,
        int acceptedCount,
        int duplicateCount,
        BigDecimal distanceM,
        WalkDetailResponse.ProgressResponse progress

) {}