package com.hamgae.community.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 코스 좋아요 (북마크 기능 제거로 좋아요 전용)
 * 한 회원이 한 코스에 한 번만 좋아요 가능 (PK: member_id + course_id)
 */
@Getter
@Entity
@Table(
        name = "course_likes",
        indexes = @Index(name = "idx_course_likes_course_id", columnList = "course_id")
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourseLike {

    @EmbeddedId
    private CourseLikeId id;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME(3)")
    private Instant createdAt;

    private CourseLike(CourseLikeId id, Instant createdAt) {
        this.id = id;
        this.createdAt = createdAt;
    }

    public static CourseLike of(Long memberId, Long courseId) {
        return new CourseLike(
                new CourseLikeId(memberId, courseId),
                Instant.now().truncatedTo(ChronoUnit.MILLIS)
        );
    }
}
