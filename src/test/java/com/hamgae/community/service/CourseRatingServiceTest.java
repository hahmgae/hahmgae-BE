package com.hamgae.community.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.hamgae.community.dto.CourseRatingRequest;
import com.hamgae.community.dto.CourseRatingResponse;
import com.hamgae.community.entity.CourseRating;
import com.hamgae.community.entity.CourseRatingId;
import com.hamgae.community.repository.CourseRatingRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.walk.dto.CompletedFollowSession;
import com.hamgae.walk.service.WalkSessionService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CourseRatingServiceTest {

    private static final Long ME = 1L;
    private static final Long COURSE_ID = 10L;
    private static final Long SESSION_ID = 100L;

    @Mock
    private CourseRatingRepository courseRatingRepository;

    @Mock
    private WalkSessionService walkSessionService;

    @InjectMocks
    private CourseRatingService courseRatingService;

    @Test
    void 처음_평가하면_새로_저장한다() {
        given(walkSessionService.getCompletedFollowSession(ME, SESSION_ID))
                .willReturn(new CompletedFollowSession(SESSION_ID, COURSE_ID));
        given(courseRatingRepository.findById(new CourseRatingId(ME, COURSE_ID)))
                .willReturn(Optional.empty());
        given(courseRatingRepository.save(any(CourseRating.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        CourseRatingResponse result =
                courseRatingService.rate(ME, COURSE_ID, new CourseRatingRequest(SESSION_ID, 4));

        assertThat(result).isEqualTo(new CourseRatingResponse(COURSE_ID, SESSION_ID, 4));
        verify(courseRatingRepository).save(any(CourseRating.class));
    }

    @Test
    void 다시_평가하면_점수와_세션을_덮어쓴다() {
        Long newSessionId = 200L;
        CourseRating existing = CourseRating.of(ME, COURSE_ID, SESSION_ID, 3);
        given(walkSessionService.getCompletedFollowSession(ME, newSessionId))
                .willReturn(new CompletedFollowSession(newSessionId, COURSE_ID));
        given(courseRatingRepository.findById(new CourseRatingId(ME, COURSE_ID)))
                .willReturn(Optional.of(existing));

        CourseRatingResponse result =
                courseRatingService.rate(ME, COURSE_ID, new CourseRatingRequest(newSessionId, 5));

        assertThat(result).isEqualTo(new CourseRatingResponse(COURSE_ID, newSessionId, 5));
        assertThat(existing.getScore()).isEqualTo(5);
        assertThat(existing.getWalkSessionId()).isEqualTo(newSessionId);
        verify(courseRatingRepository, never()).save(any());
    }

    @Test
    void 세션이_따라간_코스와_다르면_RATING_COURSE_MISMATCH() {
        given(walkSessionService.getCompletedFollowSession(ME, SESSION_ID))
                .willReturn(new CompletedFollowSession(SESSION_ID, 999L));

        assertThatThrownBy(() ->
                courseRatingService.rate(ME, COURSE_ID, new CourseRatingRequest(SESSION_ID, 4)))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.RATING_COURSE_MISMATCH);
    }

    @Test
    void 완료된_본인_세션이_아니면_NOT_FOUND() {
        given(walkSessionService.getCompletedFollowSession(ME, SESSION_ID))
                .willThrow(new CustomException(ErrorCode.NOT_FOUND));

        assertThatThrownBy(() ->
                courseRatingService.rate(ME, COURSE_ID, new CourseRatingRequest(SESSION_ID, 4)))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }
}
