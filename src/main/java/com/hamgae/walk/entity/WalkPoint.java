package com.hamgae.walk.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "walk_points")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WalkPoint {

    // walk_session_id + seq (산책 세션은 id로만 참조)
    @EmbeddedId
    private WalkPointId id;

    @Column(nullable = false)
    private int segmentNo;

    @Column(nullable = false, columnDefinition = "datetime(3)")
    private Instant recordedAt;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "accuracy_m", precision = 8, scale = 2)
    private BigDecimal accuracyM;

    // GPS 포인트 생성
    public static WalkPoint create(
            Long walkSessionId,
            Integer seq,
            int segmentNo,
            Instant recordedAt,
            BigDecimal latitude,
            BigDecimal longitude,
            BigDecimal accuracyM
    ) {
        WalkPoint point = new WalkPoint();

        point.id = new WalkPointId(walkSessionId, seq);
        point.segmentNo = segmentNo;

        point.recordedAt =
                recordedAt.truncatedTo(ChronoUnit.MILLIS);

        point.latitude =
                latitude.setScale(6, RoundingMode.HALF_UP);

        point.longitude =
                longitude.setScale(6, RoundingMode.HALF_UP);

        point.accuracyM = accuracyM == null
                ? null
                : accuracyM.setScale(2, RoundingMode.HALF_UP);

        return point;
    }
}