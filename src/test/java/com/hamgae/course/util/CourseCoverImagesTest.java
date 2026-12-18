package com.hamgae.course.util;

import com.hamgae.community.dto.CourseCardResponse;
import com.hamgae.community.dto.CourseCardRow;
import com.hamgae.community.dto.CourseDetailResponse;
import com.hamgae.course.entity.Course;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CourseCoverImagesTest {

    private Course course(boolean shared) {
        return Course.create(1L, 10L, null, "도봉 산책길", shared,
                BigDecimal.TEN, 10000L, Instant.EPOCH);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("공개 여부와 관계없이 새 코스에 등록된 커버 경로를 할당한다")
    void assignOnCreation(boolean shared) {
        assertThat(course(shared).getCoverImageUrl()).isIn(CourseCoverImages.PATHS);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "/images/courses/custom.jpg"})
    @DisplayName("목록과 상세에서 미할당 값만 기본 이미지로 표시하고 저장값은 유지한다")
    void displayWithoutChangingCourse(String stored) {
        Course course = course(true);
        ReflectionTestUtils.setField(course, "coverImageUrl", stored);
        CourseCardRow row = new CourseCardRow(1L, course.getName(), stored, 10L,
                BigDecimal.TEN, 0, null, Instant.EPOCH, "작성자", "콩이");

        String expected = stored == null || stored.isBlank() ? "/images/courses/dobong-1.jpg" : stored;
        assertThat(CourseCardResponse.of(row, false).coverImageUrl()).isEqualTo(expected);
        assertThat(CourseDetailResponse.of(course, "작성자", "콩이", false, true).coverImageUrl())
                .isEqualTo(expected);
        assertThat(course.getCoverImageUrl()).isEqualTo(stored);
    }
}
