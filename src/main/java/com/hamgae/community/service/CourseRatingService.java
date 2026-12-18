package com.hamgae.community.service;

import com.hamgae.community.dto.CourseRatingRequest;
import com.hamgae.community.dto.CourseRatingResponse;
import com.hamgae.community.entity.CourseRating;
import com.hamgae.community.entity.CourseRatingId;
import com.hamgae.community.repository.CourseRatingRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.walk.dto.CompletedFollowSession;
import com.hamgae.walk.service.WalkSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CourseRatingService {

    private final CourseRatingRepository courseRatingRepository;
    private final WalkSessionService walkSessionService;

    /**
     * 코스 따라 걷기를 완료한 회원만 별점을 남길 수 있습니다.
     * - 본인의 완료된 따라 걷기 세션이 아니면 NOT_FOUND (WalkSessionService에서 판단)
     * - 세션이 따라간 코스와 별점 코스가 다르면 RATING_COURSE_MISMATCH
     * - 이미 평가한 코스면 점수와 세션을 덮어씀
     */
    public CourseRatingResponse rate(Long memberId, Long courseId, CourseRatingRequest request) {
        CompletedFollowSession session =
                walkSessionService.getCompletedFollowSession(memberId, request.walkSessionId());

        if (!courseId.equals(session.followedCourseId())) {
            throw new CustomException(ErrorCode.RATING_COURSE_MISMATCH);
        }

        CourseRatingId ratingId = new CourseRatingId(memberId, courseId);
        CourseRating rating = courseRatingRepository.findById(ratingId)
                .map(existing -> {
                    existing.rateAgain(session.sessionId(), request.score());
                    return existing;
                })
                .orElseGet(() -> courseRatingRepository.save(
                        CourseRating.of(memberId, courseId, session.sessionId(), request.score())));

        return new CourseRatingResponse(courseId, rating.getWalkSessionId(), rating.getScore());
    }
}
