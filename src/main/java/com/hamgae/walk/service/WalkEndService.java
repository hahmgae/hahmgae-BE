package com.hamgae.walk.service;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.walk.dto.WalkCompleteResponse;
import com.hamgae.walk.dto.WalkStateResponse;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.repository.WalkSessionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class WalkEndService {

    private final WalkSessionRepository walkSessionRepository;

    // 종료 확인 창 열기
    @Transactional
    public WalkStateResponse openEndConfirm(
            Long memberId,
            Long walkId
    ) {
        WalkSession session =
                findWalkForUpdate(memberId, walkId);

        Instant now = Instant.now();

        session.openEndConfirm(now);

        return WalkStateResponse.from(session, now);
    }

    // 종료 확인 취소
    @Transactional
    public WalkStateResponse cancelEndConfirm(
            Long memberId,
            Long walkId
    ) {
        WalkSession session =
                findWalkForUpdate(memberId, walkId);

        Instant now = Instant.now();

        session.cancelEndConfirm(now);

        return WalkStateResponse.from(session, now);
    }

    // 산책 종료 확정
    @Transactional
    public WalkCompleteResponse complete(
            Long memberId,
            Long walkId
    ) {
        WalkSession session =
                findWalkForUpdate(memberId, walkId);

        session.complete(Instant.now());

        return WalkCompleteResponse.from(session);
    }

    // 수정할 세션 조회 및 잠금
    private WalkSession findWalkForUpdate(
            Long memberId,
            Long walkId
    ) {
        return walkSessionRepository
                .findForUpdate(walkId, memberId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));
    }
}