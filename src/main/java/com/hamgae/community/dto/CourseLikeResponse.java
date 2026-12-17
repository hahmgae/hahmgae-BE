package com.hamgae.community.dto;

public record CourseLikeResponse(
        Long courseId,
        boolean liked,
        int likeCount
) {
}
