package com.hamgae.community.service;

import com.hamgae.community.dto.CourseLikeResponse;
import com.hamgae.community.entity.CourseLike;
import com.hamgae.community.entity.CourseLikeId;
import com.hamgae.community.repository.CourseLikeRepository;
import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.course.service.CourseService;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 좋아요 등록/취소. 같은 요청이 반복돼도(중복 클릭) 결과가 같도록 처리합니다.
 *
 * like_count 증감은 산책 파트의 CourseService가 update 쿼리로 처리하는데,
 * 그 쿼리가 영속성 컨텍스트를 비우기(clearAutomatically) 때문에
 * course_likes 저장/삭제는 반드시 그 전에 flush 합니다.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CourseLikeService {

    private final CourseLikeRepository courseLikeRepository;
    private final CourseRepository courseRepository;
    private final CourseService courseService;

    /**
     * 좋아요 등록: 공개 코스만 가능. 이미 눌렀으면 아무것도 하지 않음.
     */
    public CourseLikeResponse like(Long memberId, Long courseId) {
        courseRepository.findById(courseId)
                .filter(course -> course.getVisibility() == CourseVisibility.PUBLIC)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));

        CourseLikeId likeId = new CourseLikeId(memberId, courseId);
        if (!courseLikeRepository.existsById(likeId)) {
            try {
                courseLikeRepository.saveAndFlush(CourseLike.of(memberId, courseId));
            } catch (DataIntegrityViolationException e) {
                // 동시에 두 번 눌러 PK가 겹친 경우
                throw new CustomException(ErrorCode.CONFLICT);
            }
            courseService.increaseLikeCount(courseId);
        }

        return new CourseLikeResponse(courseId, true, currentLikeCount(courseId));
    }

    /**
     * 좋아요 취소: 누르지 않았으면 아무것도 하지 않음.
     * - 좋아요한 뒤 코스가 비공개로 바뀌어도 취소는 가능
     * - 좋아요를 누른 적 없는 회원에게 남의 비공개 코스는 없는 코스처럼 NOT_FOUND
     *   (코스 존재 여부·좋아요 수가 노출되지 않도록)
     */
    public CourseLikeResponse unlike(Long memberId, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));

        CourseLikeId likeId = new CourseLikeId(memberId, courseId);
        boolean liked = courseLikeRepository.existsById(likeId);
        if (!liked && !course.isAccessibleBy(memberId)) {
            throw new CustomException(ErrorCode.NOT_FOUND);
        }

        if (liked) {
            courseLikeRepository.deleteById(likeId);
            courseLikeRepository.flush();
            courseService.decreaseLikeCount(courseId);
        }

        return new CourseLikeResponse(courseId, false, currentLikeCount(courseId));
    }

    private int currentLikeCount(Long courseId) {
        return courseRepository.findById(courseId)
                .map(Course::getLikeCount)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));
    }
}
