package com.hamgae.course.entity;

import com.hamgae.course.util.CourseCoverImages;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(
        name = "courses",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_courses_source_walk_session",
                columnNames = "source_walk_session_id"
        ),
        indexes = @Index(
                name = "idx_courses_visibility_published_at",
                columnList = "visibility, published_at"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 코스 작성자
    @Column(nullable = false)
    private Long authorId;

    // 코스를 만든 원본 산책 (세션당 코스 1건)
    // 시드 코스는 원본 산책이 없어서 null
    @Column(name = "source_walk_session_id")
    private Long sourceWalkSessionId;

    // 멍지도 산책 유형 (일반 산책이면 null)
    private Long walkTypeId;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CourseVisibility visibility;

    @Column(columnDefinition = "datetime(3)")
    private Instant publishedAt;

    private String coverImageUrl;

    @Column(name = "distance_m", nullable = false, precision = 11, scale = 2)
    private BigDecimal distanceM;

    // 예상 산책 시간 = 작성자가 실제로 걸은 시간(s)
    @Column(name = "expected_duration_s", nullable = false)
    private long expectedDurationS;

    // 좋아요 수 (A 파트 좋아요 등록·취소 시 +1/-1)
    @Column(nullable = false, columnDefinition = "int default 0")
    private int likeCount = 0;

    @Column(nullable = false, columnDefinition = "datetime(3)")
    private Instant createdAt;

    public boolean isAccessibleBy(Long memberId) {
        return visibility == CourseVisibility.PUBLIC || authorId.equals(memberId);
    }

    // 산책 결과로 코스 생성
    public static Course create(
            Long authorId,
            Long sourceWalkSessionId,
            Long walkTypeId,
            String name,
            boolean sharePublicly,
            BigDecimal distanceM,
            long activeDurationMs,
            Instant now
    ) {
        Course course = new Course();

        Instant createdAt =
                now.truncatedTo(ChronoUnit.MILLIS);

        course.authorId = authorId;
        course.sourceWalkSessionId = sourceWalkSessionId;
        course.walkTypeId = walkTypeId;
        course.name = name;
        course.coverImageUrl = CourseCoverImages.randomPath();
        course.distanceM = distanceM;
        course.expectedDurationS = activeDurationMs / 1000;
        course.createdAt = createdAt;

        if (sharePublicly) {
            course.visibility = CourseVisibility.PUBLIC;
            course.publishedAt = createdAt;
        } else {
            course.visibility = CourseVisibility.PRIVATE;
            course.publishedAt = null;
        }

        return course;
    }
}
