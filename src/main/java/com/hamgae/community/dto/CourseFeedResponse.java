package com.hamgae.community.dto;

import java.util.List;

/**
 * @param nextCursor 다음 페이지 요청 시 cursor 파라미터로 그대로 전달 (마지막 페이지면 null)
 */
public record CourseFeedResponse(
        List<CourseCardResponse> courses,
        String nextCursor,
        boolean hasNext
) {
}
