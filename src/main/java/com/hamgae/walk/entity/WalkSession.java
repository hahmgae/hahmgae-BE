package com.hamgae.walk.entity;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "walk_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WalkSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memberId;

    @Column(nullable = false)
    private Long dogId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String dogNameSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WalkMode mode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WalkStatus status;

    private Long walkTypeId;

    private Long followedCourseId;

    @Column(length = 150)
    private String name;

    @Column(nullable = false, columnDefinition = "datetime(3)")
    private Instant startedAt;

    @Column(columnDefinition = "datetime(3)")
    private Instant endedAt;

    @Column(columnDefinition = "datetime(3)")
    private Instant runningSinceAt;

    @Enumerated(EnumType.STRING)
    private WalkStatus statusBeforeConfirm;

    @Column(nullable = false)
    private int activeSegmentNo;

    @Column(nullable = false)
    private long activeDurationMs;

    @Column(name = "distance_m", nullable = false, precision = 11, scale = 2)
    private BigDecimal distanceM = BigDecimal.ZERO;

    @Column(precision = 8, scale = 3)
    private BigDecimal avgSpeedMps;

    // 산책 시작
    public static WalkSession start(
            Long memberId,
            Long dogId,
            String dogName,
            WalkMode mode,
            Long walkTypeId,
            Long followedCourseId,
            Instant now
    ) {
        WalkSession session = new WalkSession();

        Instant startedAt =
                now.truncatedTo(ChronoUnit.MILLIS);

        session.memberId = memberId;
        session.dogId = dogId;
        session.dogNameSnapshot = dogName;
        session.mode = mode;
        session.status = WalkStatus.RUNNING;
        session.walkTypeId = walkTypeId;
        session.followedCourseId = followedCourseId;

        session.startedAt = startedAt;
        session.runningSinceAt = startedAt;

        session.activeSegmentNo = 1;
        session.activeDurationMs = 0L;
        session.distanceM = BigDecimal.ZERO;

        return session;
    }

    // 현재 활성 산책 시간 계산
    public long activeDurationAt(Instant now) {
        if (status == WalkStatus.RUNNING
                && runningSinceAt != null) {

            long elapsed = Duration.between(
                    runningSinceAt,
                    now
            ).toMillis();

            return activeDurationMs + Math.max(0L, elapsed);
        }

        return activeDurationMs;
    }

    // 일시정지
    public void pause(Instant now) {
        if (status != WalkStatus.RUNNING) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        now = now.truncatedTo(ChronoUnit.MILLIS);

        this.activeDurationMs = activeDurationAt(now);
        this.runningSinceAt = null;
        this.status = WalkStatus.PAUSED;
    }

    // 재개
    public void resume(Instant now) {
        if (status != WalkStatus.PAUSED) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        this.runningSinceAt =
                now.truncatedTo(ChronoUnit.MILLIS);

        this.activeSegmentNo++;
        this.status = WalkStatus.RUNNING;
    }

    // GPS 누적 이동 거리 갱신
    public void updateDistance(BigDecimal distanceM) {
        this.distanceM = distanceM;
    }

    // 종료 확인 창 열기
    public void openEndConfirm(Instant now) {

        if (status != WalkStatus.RUNNING
                && status != WalkStatus.PAUSED) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        now = now.truncatedTo(ChronoUnit.MILLIS);

        this.statusBeforeConfirm = this.status;
        this.activeDurationMs = activeDurationAt(now);
        this.runningSinceAt = null;
        this.status = WalkStatus.END_CONFIRM;
    }

    // 종료 확인 취소
    public void cancelEndConfirm(Instant now) {

        if (status != WalkStatus.END_CONFIRM) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        if (statusBeforeConfirm == WalkStatus.RUNNING) {

            this.runningSinceAt =
                    now.truncatedTo(ChronoUnit.MILLIS);

            this.activeSegmentNo++;
            this.status = WalkStatus.RUNNING;

        } else if (statusBeforeConfirm == WalkStatus.PAUSED) {

            this.runningSinceAt = null;
            this.status = WalkStatus.PAUSED;

        } else {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        this.statusBeforeConfirm = null;
    }

    // 산책 종료 확정
    public void complete(Instant now) {

        if (status != WalkStatus.END_CONFIRM) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        this.endedAt =
                now.truncatedTo(ChronoUnit.MILLIS);

        this.runningSinceAt = null;
        this.statusBeforeConfirm = null;

        if (activeDurationMs > 0) {

            this.avgSpeedMps = distanceM
                    .multiply(BigDecimal.valueOf(1000))
                    .divide(
                            BigDecimal.valueOf(activeDurationMs),
                            3,
                            RoundingMode.HALF_UP
                    );

        } else {
            this.avgSpeedMps = null;
        }

        this.status = WalkStatus.COMPLETED;
    }

    public void cancel(Instant now) {
        if (status == WalkStatus.CANCELED) {
            return;
        }

        now = now.truncatedTo(ChronoUnit.MILLIS);
        this.activeDurationMs = activeDurationAt(now);
        if (endedAt == null) {
            this.endedAt = now;
        }
        this.runningSinceAt = null;
        this.statusBeforeConfirm = null;
        this.status = WalkStatus.CANCELED;
    }

    // 산책 결과 이름 저장
    public void saveName(String name) {

        if (status != WalkStatus.COMPLETED) {
            throw new CustomException(ErrorCode.CONFLICT);
        }

        this.name = name;
    }
}