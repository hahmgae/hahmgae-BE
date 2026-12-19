package com.hamgae.community.repository;

import com.hamgae.community.dto.CourseCardRow;
import com.hamgae.course.entity.Course;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * 발자국 목록 조회 전용 (읽기만 함, courses 쓰기는 산책 파트 CourseRepository 담당)
 *
 * 커서 페이지네이션: 정렬 기준 값이 같을 때를 대비해 id를 함께 비교합니다.
 * Pageable에는 PageRequest.of(0, size + 1)을 넘겨 다음 페이지 존재 여부를 판단합니다.
 */
public interface CourseFeedRepository extends Repository<Course, Long> {

    String SELECT_PUBLIC_CARDS = """
            select new com.hamgae.community.dto.CourseCardRow(
                c.id, c.name, c.coverImageUrl, c.expectedDurationS, c.distanceM,
                c.likeCount, c.walkTypeId, c.publishedAt, m.name, d.name
            )
            from Course c
            join Member m on m.id = c.authorId
            left join Dog d on d.memberId = c.authorId
            where c.visibility = com.hamgae.course.entity.CourseVisibility.PUBLIC
            """;

    // 인기순
    @Query(SELECT_PUBLIC_CARDS + " order by c.likeCount desc, c.id desc")
    List<CourseCardRow> findPopularFirstPage(Pageable pageable);

    @Query(SELECT_PUBLIC_CARDS + """
              and (c.likeCount < :likeCount or (c.likeCount = :likeCount and c.id < :id))
            order by c.likeCount desc, c.id desc
            """)
    List<CourseCardRow> findPopularAfter(
            @Param("likeCount") int likeCount,
            @Param("id") Long id,
            Pageable pageable
    );

    // 최신순 (먼저 업로드된 게 아래로)
    @Query(SELECT_PUBLIC_CARDS + " order by c.publishedAt desc, c.id desc")
    List<CourseCardRow> findLatestFirstPage(Pageable pageable);

    @Query(SELECT_PUBLIC_CARDS + """
              and (c.publishedAt < :publishedAt or (c.publishedAt = :publishedAt and c.id < :id))
            order by c.publishedAt desc, c.id desc
            """)
    List<CourseCardRow> findLatestAfter(
            @Param("publishedAt") Instant publishedAt,
            @Param("id") Long id,
            Pageable pageable
    );
}
