package com.hamgae.walk.service;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.course.entity.Course;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.dog.dto.DogSummary;
import com.hamgae.dog.service.DogService;
import com.hamgae.walk.dto.*;
import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.entity.WalkPoint;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;
import com.hamgae.walk.repository.WalkPointRepository;
import com.hamgae.walk.repository.WalkSessionRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalkService {

    private final WalkSessionRepository walkSessionRepository;
    private final WalkPointRepository walkPointRepository;
    private final CourseRepository courseRepository;
    private final DogService dogService;

    // 일반 지도 산책 시작
    @Transactional
    public WalkStartResponse startGeneral(
            Long memberId,
            WalkStartRequest request
    ) {
        if (request.mode() != WalkMode.GENERAL
                || request.walkTypeId() != null
                || request.followedCourseId() != null
                || request.recommendationId() != null
                || request.position() != null) {
            throw new CustomException(ErrorCode.INVALID_REQUEST);
        }

        // 본인 반려견인지 확인하고 이름 스냅샷 가져오기
        DogSummary dog = dogService.getOwnedDog(
                memberId,
                parseId(request.dogId())
        );

        boolean hasActiveWalk =
                walkSessionRepository.existsByMemberIdAndStatusIn(
                        memberId,
                        EnumSet.of(
                                WalkStatus.RUNNING,
                                WalkStatus.PAUSED,
                                WalkStatus.END_CONFIRM
                        )
                );

        if (hasActiveWalk) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        WalkSession session = WalkSession.start(
                memberId,
                dog.dogId(),
                dog.name(),
                WalkMode.GENERAL,
                null,
                null,
                Instant.now()
        );

        WalkSession savedSession =
                walkSessionRepository.save(session);

        return WalkStartResponse.from(savedSession);
    }

    // 산책 상태 및 결과 조회
    public WalkDetailResponse getWalk(
            Long memberId,
            Long walkId
    ) {
        WalkSession session = walkSessionRepository
                .findByIdAndMemberId(walkId, memberId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));

        List<WalkPoint> points = walkPointRepository
                .findAllById_WalkSessionIdOrderById_SeqAsc(walkId);

        // 결과 저장 전이면 코스 없음
        Long courseId = courseRepository
                .findBySourceWalkSessionId(walkId)
                .map(Course::getId)
                .orElse(null);

        return WalkDetailResponse.from(
                session,
                points,
                courseId,
                Instant.now()
        );
    }

    // 산책 일시정지
    @Transactional
    public WalkStateResponse pause(
            Long memberId,
            Long walkId
    ) {
        WalkSession session =
                findWalkForUpdate(memberId, walkId);

        Instant now = Instant.now();

        session.pause(now);

        return WalkStateResponse.from(session, now);
    }

    // 산책 재개
    @Transactional
    public WalkStateResponse resume(
            Long memberId,
            Long walkId
    ) {
        WalkSession session =
                findWalkForUpdate(memberId, walkId);

        Instant now = Instant.now();

        session.resume(now);

        return WalkStateResponse.from(session, now);
    }

    // 수정할 산책 세션 조회 및 잠금
    private WalkSession findWalkForUpdate(
            Long memberId,
            Long walkId
    ) {
        return walkSessionRepository
                .findForUpdate(walkId, memberId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));
    }

    // 문자열 ID를 Long으로 변환 (숫자가 아니면 INVALID_REQUEST)
    private Long parseId(String id) {
        try {
            return Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new CustomException(ErrorCode.INVALID_REQUEST);
        }
    }
}
