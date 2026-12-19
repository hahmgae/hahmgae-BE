package com.hamgae.community.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 목록 조회 쿼리 결과 (코스 + 작성자 이름·반려견 이름). 응답으로 바로 내보내지 않고 CourseCardResponse로 변환합니다.
 */
public record CourseCardRow(
        Long courseId,
        String name,
        String coverImageUrl,
        long expectedDurationS,
        BigDecimal distanceM,
        int likeCount,
        Long walkTypeId,
        Instant publishedAt,
        String authorName,
        String authorDogName
) {
}
