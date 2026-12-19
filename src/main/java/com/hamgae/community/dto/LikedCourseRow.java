package com.hamgae.community.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 내가 좋아한 코스 목록 조회 결과 (코스 + 작성자 이름 + 좋아요 누른 시각)
 * likedAt은 정렬·커서용이고 응답에는 CourseCardResponse로 변환해 내보냅니다.
 */
public record LikedCourseRow(
        Long courseId,
        String name,
        String coverImageUrl,
        long expectedDurationS,
        BigDecimal distanceM,
        int likeCount,
        Long walkTypeId,
        Instant publishedAt,
        String authorName,
        String authorDogName,
        Instant likedAt
) {
    public CourseCardResponse toCard() {
        CourseCardRow row = new CourseCardRow(
                courseId, name, coverImageUrl, expectedDurationS, distanceM,
                likeCount, walkTypeId, publishedAt, authorName, authorDogName
        );
        return CourseCardResponse.of(row, true);
    }
}
