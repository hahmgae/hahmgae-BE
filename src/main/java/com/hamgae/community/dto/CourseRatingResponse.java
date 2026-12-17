package com.hamgae.community.dto;

public record CourseRatingResponse(
        Long courseId,
        Long walkSessionId,
        int score
) {
}
