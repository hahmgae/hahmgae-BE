package com.hamgae.community.dto;

import com.hamgae.course.util.CourseCoverImages;
import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CourseVisibility;
import java.math.BigDecimal;

/**
 * 코스 상세 (시작점 거리·도착 판정은 산책 파트 API에서 제공)
 *
 * @param authorDogName 작성자 반려견 이름 (반려견 없는 시스템 계정이면 null)
 * @param mine 내가 만든 코스인지 (비공개 코스는 본인만 조회 가능)
 */
public record CourseDetailResponse(
        Long courseId,
        String name,
        String authorName,
        String authorDogName,
        String coverImageUrl,
        long expectedDurationS,
        BigDecimal distanceM,
        Long walkTypeId,
        int likeCount,
        boolean liked,
        boolean mine,
        CourseVisibility visibility
) {
    public static CourseDetailResponse of(Course course, String authorName, String authorDogName, boolean liked, boolean mine) {
        return new CourseDetailResponse(
                course.getId(),
                course.getName(),
                authorName,
                authorDogName,
                CourseCoverImages.displayPath(course.getCoverImageUrl()),
                course.getExpectedDurationS(),
                course.getDistanceM(),
                course.getWalkTypeId(),
                course.getLikeCount(),
                liked,
                mine,
                course.getVisibility()
        );
    }
}
