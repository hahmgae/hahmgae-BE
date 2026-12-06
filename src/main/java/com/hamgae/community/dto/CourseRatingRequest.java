package com.hamgae.community.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * @param walkSessionId 방금 완료한 코스 따라 걷기 산책 세션 ID
 * @param score         별점 1~5
 */
public record CourseRatingRequest(
        @NotNull(message = "산책 세션 ID가 필요합니다.")
        Long walkSessionId,

        @NotNull(message = "별점을 선택해 주세요.")
        @Min(value = 1, message = "별점은 1점 이상이어야 합니다.")
        @Max(value = 5, message = "별점은 5점 이하여야 합니다.")
        Integer score
) {
}
