package com.hamgae.member.dto;

import java.math.BigDecimal;

/**
 * 산책 통계 집계 쿼리 결과. 산책 기록이 없으면 합계(sum)는 null로 옵니다.
 */
public record WalkStatsRow(
        Long walkCount,
        BigDecimal distanceSumM,
        Long durationSumMs
) {
}
