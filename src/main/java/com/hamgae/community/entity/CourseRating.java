package com.hamgae.community.entity;

import com.hamgae.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;

/**
 * 코스 따라 걷기 완료 후 별점
 * - 한 회원이 한 코스에 별점 1개 (PK: member_id + course_id), 다시 평가하면 덮어쓰기
 * - walk_session_id는 가장 최근에 평가한 산책 세션 (세션당 별점 1개)
 */
@Getter
@Entity
@Table(
        name = "course_ratings",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_course_ratings_walk_session_id",
                columnNames = "walk_session_id"
        )
)
@Check(constraints = "score between 1 and 5")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourseRating extends BaseTimeEntity {

    public static final int MIN_SCORE = 1;
    public static final int MAX_SCORE = 5;

    @EmbeddedId
    private CourseRatingId id;

    @Column(name = "walk_session_id", nullable = false)
    private Long walkSessionId;

    @Column(nullable = false, columnDefinition = "TINYINT")
    private int score;

    private CourseRating(CourseRatingId id, Long walkSessionId, int score) {
        this.id = id;
        this.walkSessionId = walkSessionId;
        this.score = score;
    }

    public static CourseRating of(Long memberId, Long courseId, Long walkSessionId, int score) {
        return new CourseRating(new CourseRatingId(memberId, courseId), walkSessionId, score);
    }

    /**
     * 같은 코스를 다시 평가하면 점수와 세션을 최근 것으로 덮어씁니다.
     */
    public void rateAgain(Long walkSessionId, int score) {
        this.walkSessionId = walkSessionId;
        this.score = score;
    }
}
