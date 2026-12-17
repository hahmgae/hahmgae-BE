package com.hamgae.walk.service;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.walk.dto.WalkGpsRequest;
import com.hamgae.walk.dto.WalkGpsResponse;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WalkGpsService {

    private static final long CLOCK_SKEW_SECONDS = 30;

    private final WalkSessionRepository walkSessionRepository;
    private final WalkPointRepository walkPointRepository;
    private final CourseProgressService courseProgressService;

    @PersistenceContext
    private EntityManager entityManager;

    // GPS 포인트 저장 및 지표 갱신
    @Transactional
    public WalkGpsResponse uploadPoints(
            Long memberId,
            Long walkId,
            WalkGpsRequest request
    ) {

        // 산책 세션 조회 및 잠금
        WalkSession session = walkSessionRepository
                .findForUpdate(walkId, memberId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));

        // 기존 GPS 기록 조회
        List<WalkPoint> points = new ArrayList<>(
                walkPointRepository
                        .findAllById_WalkSessionIdOrderById_SeqAsc(
                                walkId
                        )
        );

        Map<Integer, WalkPoint> pointMap = new HashMap<>();

        for (WalkPoint point : points) {
            pointMap.put(point.getId().getSeq(), point);
        }

        int acceptedCount = 0;
        int duplicateCount = 0;

        Instant latest = Instant.now().plusSeconds(CLOCK_SKEW_SECONDS);

        // 새 GPS 포인트 처리
        for (WalkGpsRequest.Point input : request.points()) {

            WalkPoint candidate = WalkPoint.create(
                    session.getId(),
                    input.seq(),
                    input.segmentNo(),
                    input.recordedAt(),
                    input.latitude(),
                    input.longitude(),
                    input.accuracyM()
            );

            WalkPoint existing = pointMap.get(input.seq());

            // 동일 GPS 기록 재전송 확인
            if (existing != null) {

                if (!samePoint(existing, candidate)) {
                    throw new CustomException(
                            ErrorCode.CONFLICT
                    );
                }

                duplicateCount++;
                continue;
            }

            // 진행 중인 산책만 새 GPS 기록 허용
            if (session.getStatus() != WalkStatus.RUNNING) {
                throw new CustomException(
                        ErrorCode.CONFLICT
                );
            }

            // 현재 활성 구간인지 확인
            if (input.segmentNo()
                    != session.getActiveSegmentNo()) {

                throw new CustomException(
                        ErrorCode.CONFLICT
                );
            }

            WalkPoint lastPoint = points.isEmpty()
                    ? null
                    : points.get(points.size() - 1);

            // GPS 순번 검증
            int expectedSeq = lastPoint == null
                    ? 0
                    : lastPoint.getId().getSeq() + 1;

            if (input.seq() != expectedSeq) {
                throw new CustomException(
                        ErrorCode.CONFLICT
                );
            }

            // 동일 기록의 재전송은 앞에서 처리한다. 새 기록은 구간을 넘어도 시간순이어야 한다.
            Instant recordedAt = candidate.getRecordedAt();
            if (recordedAt.isBefore(session.getRunningSinceAt().minusSeconds(CLOCK_SKEW_SECONDS))
                    || recordedAt.isAfter(latest)
                    || (lastPoint != null && !recordedAt.isAfter(lastPoint.getRecordedAt()))) {

                throw new CustomException(
                        ErrorCode.INVALID_REQUEST
                );
            }

            // GPS 기록 저장
            entityManager.persist(candidate);

            points.add(candidate);
            pointMap.put(input.seq(), candidate);

            acceptedCount++;
        }

        // 누적 거리 계산 및 저장
        if (acceptedCount > 0) {
            BigDecimal distance =
                    GpsMetrics.totalDistanceM(points);

            session.updateDistance(distance);
        }

        // 현재 속도 계산
        BigDecimal currentSpeed =
                GpsMetrics.currentSpeedMps(session, points);

        return new WalkGpsResponse(
                session.getId().toString(),
                session.getStatus(),
                session.getActiveSegmentNo(),
                session.activeDurationAt(Instant.now()),
                currentSpeed,
                acceptedCount,
                duplicateCount,
                session.getDistanceM(),
                courseProgressService.progress(session, points)
        );
    }

    // 동일한 GPS 포인트인지 확인
    private boolean samePoint(
            WalkPoint first,
            WalkPoint second
    ) {
        return first.getSegmentNo()
                == second.getSegmentNo()

                && first.getRecordedAt()
                .equals(second.getRecordedAt())

                && sameNumber(
                first.getLatitude(),
                second.getLatitude()
        )

                && sameNumber(
                first.getLongitude(),
                second.getLongitude()
        )

                && sameNumber(
                first.getAccuracyM(),
                second.getAccuracyM()
        );
    }

    // 소수점 자릿수 차이를 제외한 숫자 비교
    private boolean sameNumber(
            BigDecimal first,
            BigDecimal second
    ) {
        if (first == null || second == null) {
            return first == second;
        }

        return first.compareTo(second) == 0;
    }
}