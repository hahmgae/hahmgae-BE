package com.hamgae.walk.dto;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.walk.entity.WalkSession;

import java.time.Instant;

public record WalkResultResponse(

        String walkId,
        String name,
        String courseId,
        CourseVisibility visibility,
        Instant publishedAt

) {
    public static WalkResultResponse from(
            WalkSession session,
            Course course
    ) {
        return new WalkResultResponse(
                session.getId().toString(),
                session.getName(),
                course.getId().toString(),
                course.getVisibility(),
                course.getPublishedAt()
        );
    }
}
