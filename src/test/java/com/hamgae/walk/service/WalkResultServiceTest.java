package com.hamgae.walk.service;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.walk.dto.WalkResultRequest;
import com.hamgae.walk.dto.WalkResultResponse;
import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.entity.WalkPoint;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.repository.WalkPointRepository;
import com.hamgae.walk.repository.WalkSessionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalkResultServiceTest {

    private static final Long MEMBER_ID = 1L;
    private static final Long WALK_ID = 100L;
    private static final Long COURSE_ID = 10L;
    private static final Instant T0 =
            Instant.parse("2026-12-02T01:00:00Z");

    @Mock
    private WalkSessionRepository walkSessionRepository;

    @Mock
    private WalkPointRepository walkPointRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private WalkResultService walkResultService;

    @BeforeEach
    void setUp() {
        // @PersistenceContext 필드는 생성자 주입이 아니라 직접 넣어줌
        ReflectionTestUtils.setField(
                walkResultService, "entityManager", entityManager
        );
    }

    // 완료된 산책 세션
    private WalkSession completedSession() {
        WalkSession session = WalkSession.start(
                MEMBER_ID, 7L, "콩이", WalkMode.GENERAL, null, null, T0
        );
        ReflectionTestUtils.setField(session, "id", WALK_ID);
        session.updateDistance(new BigDecimal("80.00"));
        session.openEndConfirm(T0.plusSeconds(60));
        session.complete(T0.plusSeconds(61));
        return session;
    }

    private WalkPoint point(int seq, int secondsAfter, String latitude) {
        return WalkPoint.create(
                WALK_ID,
                seq,
                1,
                T0.plusSeconds(secondsAfter),
                new BigDecimal(latitude),
                new BigDecimal("127.016400"),
                BigDecimal.valueOf(5)
        );
    }

    private Course savedCourse(String name, boolean sharePublicly) {
        Course course = Course.create(
                MEMBER_ID, WALK_ID, null, name, sharePublicly,
                new BigDecimal("80.00"), 60_000L, T0.plusSeconds(70)
        );
        ReflectionTestUtils.setField(course, "id", COURSE_ID);
        return course;
    }

    private void assertErrorCode(Runnable action, ErrorCode errorCode) {
        assertThatThrownBy(action::run)
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(errorCode);
    }

    @Test
    @DisplayName("결과를 저장하면 이름을 공백 제거해 저장하고 코스와 경로 스냅샷을 만든다")
    void saveResult_success() {
        WalkSession session = completedSession();

        when(walkSessionRepository.findForUpdate(WALK_ID, MEMBER_ID))
                .thenReturn(Optional.of(session));
        when(courseRepository.findBySourceWalkSessionId(WALK_ID))
                .thenReturn(Optional.empty());
        when(walkPointRepository
                .findAllById_WalkSessionIdOrderById_SeqAsc(WALK_ID))
                .thenReturn(List.of(
                        point(0, 0, "37.651200"),
                        point(1, 10, "37.651300"),
                        point(2, 20, "37.651400")
                ));
        when(courseRepository.save(any(Course.class)))
                .thenAnswer(invocation -> {
                    Course course = invocation.getArgument(0);
                    ReflectionTestUtils.setField(course, "id", COURSE_ID);
                    return course;
                });

        WalkResultResponse response = walkResultService.saveResult(
                MEMBER_ID,
                WALK_ID,
                new WalkResultRequest("  콩이와 도봉천  ", true)
        );

        assertThat(response.name()).isEqualTo("콩이와 도봉천");
        assertThat(response.courseId()).isEqualTo("10");
        assertThat(response.visibility()).isEqualTo(CourseVisibility.PUBLIC);
        assertThat(response.publishedAt()).isNotNull();
        assertThat(session.getName()).isEqualTo("콩이와 도봉천");
        verify(entityManager, times(3)).persist(any(CoursePoint.class));
    }

    @Test
    @DisplayName("비공개로 저장하면 PRIVATE이고 공개 시각은 null이다")
    void saveResult_private() {
        WalkSession session = completedSession();

        when(walkSessionRepository.findForUpdate(WALK_ID, MEMBER_ID))
                .thenReturn(Optional.of(session));
        when(courseRepository.findBySourceWalkSessionId(WALK_ID))
                .thenReturn(Optional.empty());
        when(walkPointRepository
                .findAllById_WalkSessionIdOrderById_SeqAsc(WALK_ID))
                .thenReturn(List.of(
                        point(0, 0, "37.651200"),
                        point(1, 10, "37.651300")
                ));
        when(courseRepository.save(any(Course.class)))
                .thenAnswer(invocation -> {
                    Course course = invocation.getArgument(0);
                    ReflectionTestUtils.setField(course, "id", COURSE_ID);
                    return course;
                });

        WalkResultResponse response = walkResultService.saveResult(
                MEMBER_ID,
                WALK_ID,
                new WalkResultRequest("콩이와 도봉천", false)
        );

        assertThat(response.visibility()).isEqualTo(CourseVisibility.PRIVATE);
        assertThat(response.publishedAt()).isNull();
    }

    @Test
    @DisplayName("같은 값으로 다시 저장하면 기존 결과를 반환하고 코스를 새로 만들지 않는다")
    void saveResult_sameRetry_returnsExisting() {
        WalkSession session = completedSession();
        session.saveName("콩이와 도봉천");
        Course course = savedCourse("콩이와 도봉천", true);
        ReflectionTestUtils.setField(course, "coverImageUrl", "/images/courses/existing.jpg");

        when(walkSessionRepository.findForUpdate(WALK_ID, MEMBER_ID))
                .thenReturn(Optional.of(session));
        when(courseRepository.findBySourceWalkSessionId(WALK_ID))
                .thenReturn(Optional.of(course));

        WalkResultResponse response = walkResultService.saveResult(
                MEMBER_ID,
                WALK_ID,
                new WalkResultRequest("  콩이와 도봉천 ", true)
        );

        assertThat(response.courseId()).isEqualTo("10");
        assertThat(response.publishedAt()).isEqualTo(course.getPublishedAt());
        assertThat(course.getCoverImageUrl()).isEqualTo("/images/courses/existing.jpg");
        verify(courseRepository, never()).save(any());
        verifyNoInteractions(walkPointRepository, entityManager);
    }

    @Test
    @DisplayName("이미 저장된 결과와 다른 값으로 저장하면 CONFLICT")
    void saveResult_differentRetry_conflict() {
        WalkSession session = completedSession();
        session.saveName("콩이와 도봉천");
        Course course = savedCourse("콩이와 도봉천", true);

        when(walkSessionRepository.findForUpdate(WALK_ID, MEMBER_ID))
                .thenReturn(Optional.of(session));
        when(courseRepository.findBySourceWalkSessionId(WALK_ID))
                .thenReturn(Optional.of(course));

        assertErrorCode(
                () -> walkResultService.saveResult(
                        MEMBER_ID,
                        WALK_ID,
                        new WalkResultRequest("콩이와 도봉천", false)
                ),
                ErrorCode.CONFLICT
        );
    }

    @Test
    @DisplayName("완료되지 않은 산책이면 CONFLICT")
    void saveResult_notCompleted_conflict() {
        WalkSession session = WalkSession.start(
                MEMBER_ID, 7L, "콩이", WalkMode.GENERAL, null, null, T0
        );

        when(walkSessionRepository.findForUpdate(WALK_ID, MEMBER_ID))
                .thenReturn(Optional.of(session));

        assertErrorCode(
                () -> walkResultService.saveResult(
                        MEMBER_ID,
                        WALK_ID,
                        new WalkResultRequest("콩이와 도봉천", true)
                ),
                ErrorCode.CONFLICT
        );
    }

    @Test
    @DisplayName("본인 산책이 없으면 NOT_FOUND")
    void saveResult_notFound() {
        when(walkSessionRepository.findForUpdate(WALK_ID, MEMBER_ID))
                .thenReturn(Optional.empty());

        assertErrorCode(
                () -> walkResultService.saveResult(
                        MEMBER_ID,
                        WALK_ID,
                        new WalkResultRequest("콩이와 도봉천", true)
                ),
                ErrorCode.NOT_FOUND
        );
    }

    @Test
    @DisplayName("이름이 공백뿐이거나 150자를 넘으면 INVALID_REQUEST")
    void saveResult_invalidName() {
        assertErrorCode(
                () -> walkResultService.saveResult(
                        MEMBER_ID,
                        WALK_ID,
                        new WalkResultRequest("   ", true)
                ),
                ErrorCode.INVALID_REQUEST
        );

        assertErrorCode(
                () -> walkResultService.saveResult(
                        MEMBER_ID,
                        WALK_ID,
                        new WalkResultRequest("가".repeat(151), true)
                ),
                ErrorCode.INVALID_REQUEST
        );

        verifyNoInteractions(walkSessionRepository);
    }

    @Test
    @DisplayName("유효 좌표가 2개 미만이면 UNPROCESSABLE이고 이름도 저장하지 않는다")
    void saveResult_noValidPath_unprocessable() {
        WalkSession session = completedSession();

        when(walkSessionRepository.findForUpdate(WALK_ID, MEMBER_ID))
                .thenReturn(Optional.of(session));
        when(courseRepository.findBySourceWalkSessionId(WALK_ID))
                .thenReturn(Optional.empty());
        when(walkPointRepository
                .findAllById_WalkSessionIdOrderById_SeqAsc(WALK_ID))
                .thenReturn(List.of(point(0, 0, "37.651200")));

        assertErrorCode(
                () -> walkResultService.saveResult(
                        MEMBER_ID,
                        WALK_ID,
                        new WalkResultRequest("콩이와 도봉천", true)
                ),
                ErrorCode.UNPROCESSABLE
        );

        assertThat(session.getName()).isNull();
        verify(courseRepository, never()).save(any());
    }

    @Test
    @DisplayName("좌표가 두 개여도 유효 이동 거리가 0m면 공개 코스를 저장하지 않는다")
    void zeroDistance() {
        WalkSession session = completedSession();
        session.updateDistance(BigDecimal.ZERO);
        when(walkSessionRepository.findForUpdate(WALK_ID, MEMBER_ID)).thenReturn(Optional.of(session));
        when(walkPointRepository.findAllById_WalkSessionIdOrderById_SeqAsc(WALK_ID))
                .thenReturn(List.of(point(0, 0, "37.65"), point(1, 10, "37.65")));

        assertErrorCode(() -> walkResultService.saveResult(MEMBER_ID, WALK_ID,
                new WalkResultRequest("제자리", true)), ErrorCode.UNPROCESSABLE);
        verify(courseRepository, never()).save(any());
        assertThat(session.getName()).isNull();
    }
}
