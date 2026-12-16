package com.hamgae.course.service;

import com.hamgae.course.dto.StartPointResponse;
import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.repository.CoursePointRepository;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseStartPointServiceTest {

    private static final Long AUTHOR_ID = 1L;
    private static final Long OTHER_ID = 2L;
    private static final Long COURSE_ID = 10L;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CoursePointRepository coursePointRepository;

    @InjectMocks
    private CourseStartPointService courseStartPointService;

    private Course course(boolean shared) {
        Course course = Course.create(
                AUTHOR_ID, null, null, "우이천 킁킁 한 바퀴", shared,
                new BigDecimal("2140.00"), 1_920_000L, Instant.now()
        );
        ReflectionTestUtils.setField(course, "id", COURSE_ID);
        return course;
    }

    private void givenStartPoint() {
        when(coursePointRepository.findFirstById_CourseIdOrderById_SeqAsc(COURSE_ID))
                .thenReturn(Optional.of(CoursePoint.create(
                        COURSE_ID, 3, 1,
                        new BigDecimal("37.650000"),
                        new BigDecimal("127.016000")
                )));
    }

    @Test
    @DisplayName("시작점에서 멀면 직선거리·시간을 계산하고 도착 아님")
    void notArrived() {
        when(courseRepository.findById(COURSE_ID))
                .thenReturn(Optional.of(course(true)));
        givenStartPoint();

        // 위도 0.005도 남쪽 ≈ 556m
        StartPointResponse response = courseStartPointService.estimate(
                OTHER_ID, COURSE_ID, 37.645000, 127.016000
        );

        assertThat(response.arrived()).isFalse();
        assertThat(response.startPoint().latitude()).isEqualByComparingTo("37.65");
        assertThat(response.startPoint().longitude()).isEqualByComparingTo("127.016");
        assertThat(response.distanceM()).isEqualTo(556);
        assertThat(response.walkingDurationS()).isEqualTo(464);
    }

    @Test
    @DisplayName("도착 반경 안에서도 직선거리와 예상 시간을 반환한다")
    void arrived() {
        when(courseRepository.findById(COURSE_ID))
                .thenReturn(Optional.of(course(true)));
        givenStartPoint();

        // 위도 0.0001도 ≈ 11m
        StartPointResponse response = courseStartPointService.estimate(
                OTHER_ID, COURSE_ID, 37.650100, 127.016000
        );

        assertThat(response.arrived()).isTrue();
        assertThat(response.distanceM()).isEqualTo(11);
        assertThat(response.walkingDurationS()).isEqualTo(10);
    }

    @Test
    @DisplayName("남의 비공개 코스는 NOT_FOUND")
    void othersPrivateCourse_notFound() {
        when(courseRepository.findById(COURSE_ID))
                .thenReturn(Optional.of(course(false)));

        assertThatThrownBy(() -> courseStartPointService.estimate(
                OTHER_ID, COURSE_ID, 37.65, 127.016))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
        verifyNoInteractions(coursePointRepository);
    }

    @Test
    @DisplayName("본인 비공개 코스는 조회할 수 있다")
    void ownPrivateCourse_ok() {
        when(courseRepository.findById(COURSE_ID))
                .thenReturn(Optional.of(course(false)));
        givenStartPoint();

        StartPointResponse response = courseStartPointService.estimate(
                AUTHOR_ID, COURSE_ID, 37.65, 127.016
        );

        assertThat(response.courseId()).isEqualTo("10");
    }
    @ParameterizedTest
    @CsvSource({"19.99,true", "20,true", "20.01,false"})
    @DisplayName("20m 경계를 포함해 도착을 판정한다")
    void arrivalBoundary(double distanceM, boolean expected) {
        assertThat(CourseStartPointService.isArrived(distanceM)).isEqualTo(expected);
    }

    @Test
    @DisplayName("표시 거리가 20m여도 실제 거리가 20m를 넘으면 미도착이다")
    void beforeRounding() {
        when(courseRepository.findById(COURSE_ID)).thenReturn(Optional.of(course(true)));
        givenStartPoint();

        StartPointResponse result = courseStartPointService.estimate(
                OTHER_ID, COURSE_ID, 37.650181, 127.016);

        assertThat(result.distanceM()).isEqualTo(20);
        assertThat(result.arrived()).isFalse();
    }

    @Test
    @DisplayName("코스가 없으면 좌표를 조회하지 않는다")
    void missingCourse() {
        assertThatThrownBy(() -> courseStartPointService.estimate(
                OTHER_ID, COURSE_ID, 0, 0))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
        verifyNoInteractions(coursePointRepository);
    }

    @Test
    @DisplayName("코스에 좌표가 없으면 시작점 누락을 알린다")
    void missingPoint() {
        when(courseRepository.findById(COURSE_ID)).thenReturn(Optional.of(course(true)));
        assertThatThrownBy(() -> courseStartPointService.estimate(
                OTHER_ID, COURSE_ID, 0, 0))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_START_POINT_NOT_FOUND);
    }

    @ParameterizedTest
    @CsvSource({"-91,0", "91,0", "0,-181", "0,181", "NaN,0", "0,NaN",
            "Infinity,0", "0,-Infinity"})
    @DisplayName("범위를 벗어나거나 유한하지 않은 좌표를 거부한다")
    void invalidCoordinates(double latitude, double longitude) {
        assertThatThrownBy(() -> courseStartPointService.estimate(
                OTHER_ID, COURSE_ID, latitude, longitude))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_REQUEST);
        verifyNoInteractions(courseRepository, coursePointRepository);
    }
}
