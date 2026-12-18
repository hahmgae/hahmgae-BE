package com.hamgae.member.dto;

import java.math.BigDecimal;

/**
 * 마이페이지 산책 기록 (완료된 산책만 집계)
 *
 * @param totalWalks     총 산책 횟수
 * @param totalDistanceM 총 거리(m) - km 변환은 프론트에서
 * @param totalDurationS 총 산책 시간(초, 일시정지 시간 제외) - 시간 변환은 프론트에서
 */
public record WalkStatsResponse(
        long totalWalks,
        BigDecimal totalDistanceM,
        long totalDurationS
) {
    public static WalkStatsResponse from(WalkStatsRow row) {
        long walks = row.walkCount() == null ? 0 : row.walkCount();
        BigDecimal distance = row.distanceSumM() == null ? BigDecimal.ZERO : row.distanceSumM();
        long durationMs = row.durationSumMs() == null ? 0 : row.durationSumMs();
        return new WalkStatsResponse(walks, distance, durationMs / 1000);
    }
}
