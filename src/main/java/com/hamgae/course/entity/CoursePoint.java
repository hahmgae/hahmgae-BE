package com.hamgae.course.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "course_points")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CoursePoint {

    // course_id + seq (코스는 id로만 참조), seq = 0 이 코스 시작점
    @EmbeddedId
    private CoursePointId id;

    // 구간 경계는 직선으로 잇지 않기 위해 구간 번호 보관
    @Column(nullable = false)
    private int segmentNo;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    // 경로 스냅샷 포인트 생성
    public static CoursePoint create(
            Long courseId,
            int seq,
            int segmentNo,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        CoursePoint point = new CoursePoint();

        point.id = new CoursePointId(courseId, seq);
        point.segmentNo = segmentNo;
        point.latitude = latitude;
        point.longitude = longitude;

        return point;
    }
}
