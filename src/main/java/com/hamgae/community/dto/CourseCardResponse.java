package com.hamgae.community.dto;

import com.hamgae.course.util.CourseCoverImages;
import java.math.BigDecimal;

/**
 * 발자국 목록 카드
 *
 * @param authorDogName     작성자 반려견 이름 ("콩이네 산책" 표시용, 반려견 없는 시스템 계정이면 null)
 * @param expectedDurationS 산책 시간(초) - 작성자가 실제로 걸은 시간
 * @param walkTypeId        멍지도 산책 유형 ID (일반 산책이면 null) - 태그 표시용
 * @param liked             내가 좋아요를 눌렀는지
 */
public record CourseCardResponse(
        Long courseId,
        String name,
        String authorName,
        String authorDogName,
        String coverImageUrl,
        long expectedDurationS,
        BigDecimal distanceM,
        int likeCount,
        Long walkTypeId,
        boolean liked
) {
    public static CourseCardResponse of(CourseCardRow row, boolean liked) {
        return new CourseCardResponse(
                row.courseId(),
                row.name(),
                row.authorName(),
                row.authorDogName(),
                CourseCoverImages.displayPath(row.coverImageUrl()),
                row.expectedDurationS(),
                row.distanceM(),
                row.likeCount(),
                row.walkTypeId(),
                liked
        );
    }
}
