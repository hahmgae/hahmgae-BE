package com.hamgae.recommendation.service;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.recommendation.dto.RecommendedCourseResponse;
import com.hamgae.recommendation.entity.WalkType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    private static final Long WALK_TYPE_ID = 1L;

    @Mock
    private WalkTypeService walkTypeService;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private RecommendationService recommendationService;

    private WalkType walkType() {
        WalkType walkType = WalkType.create(
                "SNIFF", "킁킁길", "설명", 1800, 1800, true, 1
        );
        ReflectionTestUtils.setField(walkType, "id", WALK_TYPE_ID);
        return walkType;
    }

    private Course course(Long id) {
        Course course = Course.create(
                1L, null, WALK_TYPE_ID, "우이천 킁킁 한 바퀴", true,
                new BigDecimal("2140.00"), 1_920_000L, Instant.now()
        );
        ReflectionTestUtils.setField(course, "id", id);
        return course;
    }

    @Test
    @DisplayName("유형의 공개 코스 중 하나를 추천한다")
    void recommend() {
        when(walkTypeService.getAvailableWalkType(WALK_TYPE_ID))
                .thenReturn(walkType());
        when(courseRepository.findIdsByWalkTypeIdAndVisibility(
                WALK_TYPE_ID, CourseVisibility.PUBLIC))
                .thenReturn(List.of(10L));
        when(courseRepository.findById(10L))
                .thenReturn(Optional.of(course(10L)));

        RecommendedCourseResponse response =
                recommendationService.recommend(WALK_TYPE_ID, null);

        assertThat(response.walkTypeId()).isEqualTo("1");
        assertThat(response.course().courseId()).isEqualTo("10");
        assertThat(response.course().expectedDurationS()).isEqualTo(1920L);
    }

    @Test
    @DisplayName("다시 추천하면 처음 코스를 제외한다")
    void recommend_excludesFirstCourse() {
        when(walkTypeService.getAvailableWalkType(WALK_TYPE_ID))
                .thenReturn(walkType());
        when(courseRepository.findIdsByWalkTypeIdAndVisibility(
                WALK_TYPE_ID, CourseVisibility.PUBLIC))
                .thenReturn(List.of(10L, 11L));
        when(courseRepository.findById(11L))
                .thenReturn(Optional.of(course(11L)));

        RecommendedCourseResponse response =
                recommendationService.recommend(WALK_TYPE_ID, 10L);

        assertThat(response.course().courseId()).isEqualTo("11");
    }

    @Test
    @DisplayName("추천할 다른 코스가 없으면 UNPROCESSABLE")
    void recommend_noCandidate_unprocessable() {
        when(walkTypeService.getAvailableWalkType(WALK_TYPE_ID))
                .thenReturn(walkType());
        when(courseRepository.findIdsByWalkTypeIdAndVisibility(
                WALK_TYPE_ID, CourseVisibility.PUBLIC))
                .thenReturn(List.of(10L));

        assertThatThrownBy(() ->
                recommendationService.recommend(WALK_TYPE_ID, 10L))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.UNPROCESSABLE);

        verify(courseRepository, never()).findById(anyLong());
    }
}
