package com.hamgae.walk.dto;

import com.hamgae.walk.entity.WalkSession;

// 다른 도메인에 제공하는 완료 산책 요약
public record CompletedFollowSession(

        Long sessionId,
        Long followedCourseId

) {
    public static CompletedFollowSession from(
            WalkSession session
    ) {
        return new CompletedFollowSession(
                session.getId(),
                session.getFollowedCourseId()
        );
    }
}
