package com.hamgae.course.repository;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CourseVisibility;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseRepository
        extends JpaRepository<Course, Long> {

    Optional<Course> findBySourceWalkSessionId(
            Long sourceWalkSessionId
    );

    // 좋아요 수 +1 (DB에서 원자적으로 증가)
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE Course c
            SET c.likeCount = c.likeCount + 1
            WHERE c.id = :courseId
            """)
    int increaseLikeCount(@Param("courseId") Long courseId);

    // 좋아요 수 -1 (0 아래로 내려가지 않음)
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE Course c
            SET c.likeCount = c.likeCount - 1
            WHERE c.id = :courseId
            AND c.likeCount > 0
            """)
    int decreaseLikeCount(@Param("courseId") Long courseId);

    // 유형별 추천 후보 코스 ID
    @Query("""
            SELECT c.id FROM Course c
            WHERE c.walkTypeId = :walkTypeId
            AND c.visibility = :visibility
            AND c.distanceM > 0
            """)
    List<Long> findIdsByWalkTypeIdAndVisibility(
            @Param("walkTypeId") Long walkTypeId,
            @Param("visibility") CourseVisibility visibility
    );
}
