package com.hamgae.community.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.hamgae.community.dto.CourseLikeResponse;
import com.hamgae.community.entity.CourseLikeId;
import com.hamgae.community.repository.CourseLikeRepository;
import com.hamgae.course.entity.Course;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.course.service.CourseService;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CourseLikeServiceTest {

    private static final Long ME = 1L;
    private static final Long COURSE_ID = 10L;

    @Mock
    private CourseLikeRepository courseLikeRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseService courseService;

    @InjectMocks
    private CourseLikeService courseLikeService;

    private static Course course(boolean isPublic, int likeCount) {
        Course course = Course.create(2L, 100L, null, "도봉 산책길", isPublic,
                BigDecimal.valueOf(1500), 1_800_000, Instant.now());
        ReflectionTestUtils.setField(course, "id", COURSE_ID);
        ReflectionTestUtils.setField(course, "likeCount", likeCount);
        return course;
    }

    @Nested
    class 좋아요_등록 {

        @Test
        void 처음_누르면_저장하고_좋아요_수를_올린다() {
            given(courseRepository.findById(COURSE_ID)).willReturn(Optional.of(course(true, 1)));
            given(courseLikeRepository.existsById(new CourseLikeId(ME, COURSE_ID))).willReturn(false);

            CourseLikeResponse result = courseLikeService.like(ME, COURSE_ID);

            verify(courseLikeRepository).saveAndFlush(any());
            verify(courseService).increaseLikeCount(COURSE_ID);
            assertThat(result).isEqualTo(new CourseLikeResponse(COURSE_ID, true, 1));
        }

        @Test
        void 이미_눌렀으면_아무것도_하지_않는다() {
            given(courseRepository.findById(COURSE_ID)).willReturn(Optional.of(course(true, 1)));
            given(courseLikeRepository.existsById(new CourseLikeId(ME, COURSE_ID))).willReturn(true);

            courseLikeService.like(ME, COURSE_ID);

            verify(courseLikeRepository, never()).saveAndFlush(any());
            verify(courseService, never()).increaseLikeCount(any());
        }

        @Test
        void 비공개_코스는_NOT_FOUND() {
            given(courseRepository.findById(COURSE_ID)).willReturn(Optional.of(course(false, 0)));

            assertThatThrownBy(() -> courseLikeService.like(ME, COURSE_ID))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.NOT_FOUND);
        }
    }

    @Nested
    class 좋아요_취소 {

        @Test
        void 눌렀던_좋아요를_삭제하고_좋아요_수를_내린다() {
            given(courseLikeRepository.existsById(new CourseLikeId(ME, COURSE_ID))).willReturn(true);
            given(courseRepository.findById(COURSE_ID)).willReturn(Optional.of(course(true, 0)));

            CourseLikeResponse result = courseLikeService.unlike(ME, COURSE_ID);

            verify(courseLikeRepository).deleteById(new CourseLikeId(ME, COURSE_ID));
            verify(courseService).decreaseLikeCount(COURSE_ID);
            assertThat(result.liked()).isFalse();
        }

        @Test
        void 누르지_않았으면_아무것도_하지_않는다() {
            given(courseLikeRepository.existsById(new CourseLikeId(ME, COURSE_ID))).willReturn(false);
            given(courseRepository.findById(COURSE_ID)).willReturn(Optional.of(course(true, 0)));

            courseLikeService.unlike(ME, COURSE_ID);

            verify(courseLikeRepository, never()).deleteById(any());
            verify(courseService, never()).decreaseLikeCount(any());
        }

        @Test
        void 눌렀던_코스가_비공개로_바뀌어도_취소할_수_있다() {
            given(courseRepository.findById(COURSE_ID)).willReturn(Optional.of(course(false, 1)));
            given(courseLikeRepository.existsById(new CourseLikeId(ME, COURSE_ID))).willReturn(true);

            CourseLikeResponse result = courseLikeService.unlike(ME, COURSE_ID);

            verify(courseLikeRepository).deleteById(new CourseLikeId(ME, COURSE_ID));
            verify(courseService).decreaseLikeCount(COURSE_ID);
            assertThat(result.liked()).isFalse();
        }

        @Test
        void 누르지_않은_남의_비공개_코스는_NOT_FOUND() {
            given(courseRepository.findById(COURSE_ID)).willReturn(Optional.of(course(false, 3)));
            given(courseLikeRepository.existsById(new CourseLikeId(ME, COURSE_ID))).willReturn(false);

            assertThatThrownBy(() -> courseLikeService.unlike(ME, COURSE_ID))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.NOT_FOUND);
            verify(courseLikeRepository, never()).deleteById(any());
            verify(courseService, never()).decreaseLikeCount(any());
        }

        @Test
        void 없는_코스는_NOT_FOUND() {
            given(courseRepository.findById(COURSE_ID)).willReturn(Optional.empty());

            assertThatThrownBy(() -> courseLikeService.unlike(ME, COURSE_ID))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.NOT_FOUND);
        }
    }
}
