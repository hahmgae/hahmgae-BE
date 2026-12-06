package com.hamgae.course.repository;

import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.entity.CoursePointId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CoursePointRepository
        extends JpaRepository<CoursePoint, CoursePointId> {

    List<CoursePoint> findAllById_CourseIdOrderById_SeqAsc(
            Long courseId
    );
}
