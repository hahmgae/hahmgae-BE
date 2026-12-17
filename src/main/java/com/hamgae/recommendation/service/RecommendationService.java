package com.hamgae.recommendation.service;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.recommendation.dto.RecommendedCourseResponse;
import com.hamgae.recommendation.dto.WalkTypeListResponse;
import com.hamgae.recommendation.entity.WalkType;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationService {

    private final WalkTypeService walkTypeService;
    private final CourseRepository courseRepository;

    public WalkTypeListResponse getWalkTypes() {
        return new WalkTypeListResponse(walkTypeService.getWalkTypes().stream()
                .map(this::toCard)
                .toList());
    }

    private WalkTypeListResponse.Item toCard(WalkType walkType) {
        var course = walkType.isAvailable()
                ? selectCourse(walkType, null).map(RecommendedCourseResponse::course).orElse(null)
                : null;
        return WalkTypeListResponse.Item.from(walkType, course);
    }

    // 유형의 공개 코스 중 1개를 무작위 추천
    // 재추천은 excludeCourseId로 처음 코스를 제외 (1회 제한은 프론트에서 버튼 숨김)
    public RecommendedCourseResponse recommend(
            Long walkTypeId,
            Long excludeCourseId
    ) {
        WalkType walkType =
                walkTypeService.getAvailableWalkType(walkTypeId);

        return selectCourse(walkType, excludeCourseId)
                .orElseThrow(() -> new CustomException(ErrorCode.UNPROCESSABLE));
    }

    private Optional<RecommendedCourseResponse> selectCourse(WalkType walkType, Long excludeCourseId) {
        List<Long> candidates = courseRepository
                .findIdsByWalkTypeIdAndVisibility(
                        walkType.getId(),
                        CourseVisibility.PUBLIC
                )
                .stream()
                .filter(id -> !id.equals(excludeCourseId))
                .toList();

        // 추천할 코스가 없음
        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        Long courseId = candidates.get(
                ThreadLocalRandom.current().nextInt(candidates.size())
        );

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));

        return Optional.of(RecommendedCourseResponse.of(walkType, course));
    }
}
