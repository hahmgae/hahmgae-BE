package com.hamgae.walk.service;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.walk.dto.CompletedFollowSession;
import com.hamgae.walk.entity.WalkStatus;
import com.hamgae.walk.repository.WalkSessionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 다른 도메인(A 파트)에서 산책 세션을 조회할 때 쓰는 서비스
@Service
@RequiredArgsConstructor
@Transactional
public class WalkSessionService {

    private final WalkSessionRepository walkSessionRepository;

    // 본인의 완료된 코스 따라가기 세션 조회
    // 본인 세션이 아니거나, 완료 상태가 아니거나, 코스를 따라가지 않았으면 NOT_FOUND
    public CompletedFollowSession getCompletedFollowSession(
            Long memberId,
            Long sessionId
    ) {
        return walkSessionRepository
                // 별점 저장 트랜잭션이 끝날 때까지 취소와 같은 세션을 잠근다.
                .findForUpdate(sessionId, memberId)
                .filter(session ->
                        session.getStatus() == WalkStatus.COMPLETED)
                .filter(session ->
                        session.getFollowedCourseId() != null)
                .map(CompletedFollowSession::from)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));
    }
}
