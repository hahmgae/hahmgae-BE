package com.hamgae.community.repository;

import com.hamgae.community.entity.CourseLike;
import com.hamgae.community.entity.CourseLikeId;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseLikeRepository extends JpaRepository<CourseLike, CourseLikeId> {

    // 목록 화면에서 내가 좋아요한 코스 ID만 한 번에 조회
    @Query("""
            select l.id.courseId
            from CourseLike l
            where l.id.memberId = :memberId
              and l.id.courseId in :courseIds
            """)
    List<Long> findLikedCourseIds(
            @Param("memberId") Long memberId,
            @Param("courseIds") Collection<Long> courseIds
    );
}
