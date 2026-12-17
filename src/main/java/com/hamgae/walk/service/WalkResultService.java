package com.hamgae.walk.service;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.walk.dto.WalkResultRequest;
import com.hamgae.walk.dto.WalkResultResponse;
import com.hamgae.walk.entity.WalkPoint;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;
import com.hamgae.walk.repository.WalkPointRepository;
import com.hamgae.walk.repository.WalkSessionRepository;
import com.hamgae.walk.util.GpsMetrics;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class WalkResultService {

    private static final int NAME_MAX_LENGTH = 150;

    private final WalkSessionRepository walkSessionRepository;
    private final WalkPointRepository walkPointRepository;
    private final CourseRepository courseRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // 산책 결과 이름 저장 및 코스 생성
    @Transactional
    public WalkResultResponse saveResult(
            Long memberId,
            Long walkId,
            WalkResultRequest request
    ) {
        String name = validateName(request.name());
        boolean sharePublicly = request.sharePublicly();

        // 완료 세션 조회 및 잠금
        WalkSession session = walkSessionRepository
                .findForUpdate(walkId, memberId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));

        if (session.getStatus() != WalkStatus.COMPLETED) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        // 이미 저장된 결과면 동일 요청만 허용
        Optional<Course> existing =
                courseRepository.findBySourceWalkSessionId(walkId);

        if (existing.isPresent()) {
            Course course = existing.get();

            if (!sameResult(session, course, name, sharePublicly)) {
                throw new CustomException(ErrorCode.CONFLICT);
            }

            return WalkResultResponse.from(session, course);
        }

        // 유효 경로 확인 (오차가 크거나 튄 좌표는 코스에서 제외)
        List<WalkPoint> points = GpsMetrics.validPoints(
                walkPointRepository
                        .findAllById_WalkSessionIdOrderById_SeqAsc(walkId)
        );

        if (session.getDistanceM().signum() <= 0 || !hasValidPath(points)) {
            throw new CustomException(ErrorCode.UNPROCESSABLE);
        }

        session.saveName(name);

        // 코스 생성
        Course course = courseRepository.save(
                Course.create(
                        memberId,
                        walkId,
                        session.getWalkTypeId(),
                        name,
                        sharePublicly,
                        session.getDistanceM(),
                        session.getActiveDurationMs(),
                        Instant.now()
                )
        );

        // 경로 스냅샷 저장 (seq는 0부터 다시 매김)
        // 복합키를 직접 지정하므로 merge 조회 없이 persist
        for (int i = 0; i < points.size(); i++) {
            WalkPoint point = points.get(i);

            entityManager.persist(
                    CoursePoint.create(
                            course.getId(),
                            i,
                            point.getSegmentNo(),
                            point.getLatitude(),
                            point.getLongitude()
                    )
            );
        }

        return WalkResultResponse.from(session, course);
    }

    // 이름 공백 제거 후 길이 검증
    private String validateName(String rawName) {
        String name = rawName == null ? "" : rawName.strip();

        if (name.isEmpty()
                || name.codePointCount(0, name.length())
                > NAME_MAX_LENGTH) {
            throw new CustomException(ErrorCode.INVALID_REQUEST);
        }

        return name;
    }

    // 같은 구간 안에 이어진 유효 좌표가 2개 이상 있는지 확인
    private boolean hasValidPath(List<WalkPoint> points) {
        for (int i = 1; i < points.size(); i++) {
            if (points.get(i - 1).getSegmentNo()
                    == points.get(i).getSegmentNo()) {
                return true;
            }
        }

        return false;
    }

    // 재전송 요청이 기존 결과와 같은지 확인
    private boolean sameResult(
            WalkSession session,
            Course course,
            String name,
            boolean sharePublicly
    ) {
        CourseVisibility visibility = sharePublicly
                ? CourseVisibility.PUBLIC
                : CourseVisibility.PRIVATE;

        return name.equals(session.getName())
                && visibility == course.getVisibility();
    }
}
