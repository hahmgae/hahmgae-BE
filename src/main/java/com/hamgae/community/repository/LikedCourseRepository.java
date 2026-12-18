package com.hamgae.community.repository;

import com.hamgae.community.dto.LikedCourseRow;
import com.hamgae.community.entity.CourseLike;
import com.hamgae.community.entity.CourseLikeId;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * 마이페이지 - 내가 좋아한 코스 목록 조회 전용
 *
 * 좋아요 누른 시각 최신순, 같은 시각이면 코스 id 내림차순.
 * 좋아요 후 작성자가 비공개로 바꾼 남의 코스는 제외합니다 (공개 코스 + 내 코스만).
 * Pageable에는 PageRequest.of(0, size + 1)을 넘겨 다음 페이지 존재 여부를 판단합니다.
 */
public interface LikedCourseRepository extends Repository<CourseLike, CourseLikeId> {

    String SELECT_LIKED_CARDS = """
            select new com.hamgae.community.dto.LikedCourseRow(
                c.id, c.name, c.coverImageUrl, c.expectedDurationS, c.distanceM,
                c.likeCount, c.walkTypeId, c.publishedAt, m.name, d.name, l.createdAt
            )
            from CourseLike l
            join Course c on c.id = l.id.courseId
            join Member m on m.id = c.authorId
            left join Dog d on d.memberId = c.authorId
            where l.id.memberId = :memberId
              and (c.visibility = com.hamgae.course.entity.CourseVisibility.PUBLIC
                   or c.authorId = :memberId)
            """;

    @Query(SELECT_LIKED_CARDS + " order by l.createdAt desc, c.id desc")
    List<LikedCourseRow> findFirstPage(@Param("memberId") Long memberId, Pageable pageable);

    @Query(SELECT_LIKED_CARDS + """
              and (l.createdAt < :likedAt or (l.createdAt = :likedAt and c.id < :id))
            order by l.createdAt desc, c.id desc
            """)
    List<LikedCourseRow> findAfter(
            @Param("memberId") Long memberId,
            @Param("likedAt") Instant likedAt,
            @Param("id") Long id,
            Pageable pageable
    );
}
