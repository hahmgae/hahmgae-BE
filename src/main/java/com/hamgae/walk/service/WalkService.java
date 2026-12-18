package com.hamgae.walk.service;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.course.entity.Course;
import com.hamgae.course.service.CourseRouteService;
import com.hamgae.walk.dto.WalkDetailResponse.ProgressResponse;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.dog.dto.DogSummary;
import com.hamgae.dog.service.DogService;
import com.hamgae.recommendation.service.WalkTypeService;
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
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalkService {

    private static final Set<WalkStatus> ACTIVE_STATUSES = Set.of(
            WalkStatus.RUNNING, WalkStatus.PAUSED, WalkStatus.END_CONFIRM
    );

    private final WalkSessionRepository walkSessionRepository;
    private final WalkPointRepository walkPointRepository;
    private final CourseRepository courseRepository;
    private final DogService dogService;
    private final WalkTypeService walkTypeService;
    private final CourseProgressService courseProgressService;
    private final CourseRouteService courseRouteService;

    // 산책 시작 (GENERAL, DOG_MAP, COURSE_GUIDED)
    @Transactional
    public WalkStartResponse start(
            Long memberId,
            WalkStartRequest request
    ) {
        if (request.recommendationId() != null
                || (request.mode() != WalkMode.COURSE_GUIDED && request.position() != null)) {
            throw new CustomException(ErrorCode.INVALID_REQUEST);
        }

        // 첫 조회부터 회원 행을 잠가 같은 회원의 시작 요청이 앞선 커밋을 보도록 한다.
        walkSessionRepository.lockMemberForStart(memberId)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));

        ProgressResponse progress = null;
        Long walkTypeId = null;
        Long followedCourseId = null;

        switch (request.mode()) {

            case GENERAL -> {
                // 일반 지도는 유형·코스 없이 시작
                if (request.walkTypeId() != null
                        || request.followedCourseId() != null) {
                    throw new CustomException(ErrorCode.INVALID_REQUEST);
                }
            }

            case DOG_MAP -> {
                // 유형 필수, 대표 코스를 따라가면 코스 ID 추가
                if (request.walkTypeId() == null) {
                    throw new CustomException(ErrorCode.INVALID_REQUEST);
                }

                walkTypeId = walkTypeService
                        .getAvailableWalkType(request.walkTypeId())
                        .getId();

                if (request.followedCourseId() != null) {
                    Course course = courseRouteService.accessibleCourse(
                            memberId,
                            request.followedCourseId()
                    );

                    // 대표 코스는 고른 유형과 같아야 함
                    if (!walkTypeId.equals(course.getWalkTypeId())) {
                        throw new CustomException(ErrorCode.INVALID_REQUEST);
                    }

                    followedCourseId = course.getId();
                }
            }

            case COURSE_GUIDED -> {
                // 따라갈 코스 필수, 유형은 코스에서 복사
                if (request.followedCourseId() == null || request.position() == null
                        || request.walkTypeId() != null) {
                    throw new CustomException(ErrorCode.INVALID_REQUEST);
                }

                Course course = courseRouteService.accessibleCourse(
                        memberId, request.followedCourseId()
                );
                followedCourseId = course.getId();
                progress = courseProgressService.start(followedCourseId, request.position());
                walkTypeId = course.getWalkTypeId();
            }
        }

        // 본인 반려견인지 확인하고 이름 스냅샷 가져오기
        DogSummary dog = dogService.getOwnedDog(
                memberId,
                request.dogId()
        );

        boolean hasActiveWalk =
                walkSessionRepository.existsByMemberIdAndStatusIn(
                        memberId,
                        ACTIVE_STATUSES
                );

        if (hasActiveWalk) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        WalkSession session = WalkSession.start(
                memberId,
                dog.dogId(),
                dog.name(),
                request.mode(),
                walkTypeId,
                followedCourseId,
                Instant.now()
        );

        WalkSession savedSession =
                walkSessionRepository.save(session);

        return WalkStartResponse.from(savedSession, progress);
    }

    public ActiveWalkResponse getActiveWalk(Long memberId) {
        return walkSessionRepository
                .findFirstByMemberIdAndStatusInOrderByIdDesc(memberId, ACTIVE_STATUSES)
                .map(session -> {
                    List<WalkPoint> points = sessionPoints(session);
                    // 상세 경로에서 제외된 GPS도 저장 순번은 이미 사용했다.
                    int nextSeq = points.isEmpty() ? 0 : points.getLast().getId().getSeq() + 1;
                    return new ActiveWalkResponse(
                            session.getDogId(), nextSeq, detail(session, points, null)
                    );
                })
                .orElse(null);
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

        // 결과 저장 전이면 코스 없음
        Long courseId = courseRepository
                .findBySourceWalkSessionId(walkId)
                .map(Course::getId)
                .orElse(null);

        return detail(session, sessionPoints(session), courseId);
    }

    private List<WalkPoint> sessionPoints(WalkSession session) {
        return walkPointRepository.findAllById_WalkSessionIdOrderById_SeqAsc(session.getId());
    }

    private WalkDetailResponse detail(WalkSession session, List<WalkPoint> points, Long courseId) {
        return WalkDetailResponse.from(
                session,
                points,
                courseId,
                courseProgressService.progress(session, points),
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
}
