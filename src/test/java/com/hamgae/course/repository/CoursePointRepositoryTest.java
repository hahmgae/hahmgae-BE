package com.hamgae.course.repository;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CoursePointRepositoryTest {

    @Autowired
    private CourseRepository courses;

    @Autowired
    private CoursePointRepository points;

    private Long createCourse() {
        return courses.save(Course.create(1L, null, null, "테스트", true,
                BigDecimal.ZERO, 0L, Instant.now())).getId();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 3})
    @DisplayName("해당 코스에서 저장 순서와 관계없이 가장 작은 seq를 조회한다")
    void firstPoint(int firstSeq) {
        Long courseId = createCourse();
        points.save(CoursePoint.create(createCourse(), 0, 1, BigDecimal.ZERO, BigDecimal.ZERO));
        assertThat(points.findFirstById_CourseIdOrderById_SeqAsc(courseId)).isEmpty();

        points.save(CoursePoint.create(courseId, 7, 1, BigDecimal.ONE, BigDecimal.ONE));
        points.save(CoursePoint.create(courseId, firstSeq, 1, BigDecimal.ZERO, BigDecimal.ZERO));

        CoursePoint first = points.findFirstById_CourseIdOrderById_SeqAsc(courseId).orElseThrow();
        assertThat(first.getId().getSeq()).isEqualTo(firstSeq);
        assertThat(first.getId().getCourseId()).isEqualTo(courseId);
    }
}
