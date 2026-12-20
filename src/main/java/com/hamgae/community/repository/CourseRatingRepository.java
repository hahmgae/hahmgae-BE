package com.hamgae.community.repository;

import com.hamgae.community.entity.CourseRating;
import com.hamgae.community.entity.CourseRatingId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRatingRepository extends JpaRepository<CourseRating, CourseRatingId> {
    boolean existsByWalkSessionId(Long walkSessionId);
}
