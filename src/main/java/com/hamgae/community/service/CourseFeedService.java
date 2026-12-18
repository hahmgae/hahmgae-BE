package com.hamgae.community.service;

import com.hamgae.community.dto.CourseCardResponse;
import com.hamgae.community.dto.CourseCardRow;
import com.hamgae.community.dto.CourseDetailResponse;
import com.hamgae.community.dto.CourseFeedResponse;
import com.hamgae.community.dto.CourseSort;
import com.hamgae.community.entity.CourseLikeId;
import com.hamgae.community.repository.CourseFeedRepository;
import com.hamgae.community.repository.CourseLikeRepository;
import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseFeedService {

    static final int MAX_PAGE_SIZE = 50;

    private final CourseFeedRepository courseFeedRepository;
    private final CourseLikeRepository courseLikeRepository;
    private final CourseRepository courseRepository;
    private final MemberRepository memberRepository;
    private final DogRepository dogRepository;

    /**
     * 공개 코스 목록 (커서 기반 페이지네이션)
     */
    public CourseFeedResponse getFeed(Long memberId, CourseSort sort, String cursor, int size) {
        int pageSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        Pageable limitPlusOne = PageRequest.of(0, pageSize + 1);
        FeedCursor after = (cursor == null || cursor.isBlank()) ? null : FeedCursor.decode(cursor);

        List<CourseCardRow> rows = switch (sort) {
            case POPULAR -> after == null
                    ? courseFeedRepository.findPopularFirstPage(limitPlusOne)
                    : courseFeedRepository.findPopularAfter((int) after.key(), after.id(), limitPlusOne);
            case LATEST -> after == null
                    ? courseFeedRepository.findLatestFirstPage(limitPlusOne)
                    : courseFeedRepository.findLatestAfter(
                            Instant.ofEpochMilli(after.key()), after.id(), limitPlusOne);
        };

        boolean hasNext = rows.size() > pageSize;
        List<CourseCardRow> page = hasNext ? rows.subList(0, pageSize) : rows;

        Set<Long> likedCourseIds = page.isEmpty()
                ? Set.of()
                : new HashSet<>(courseLikeRepository.findLikedCourseIds(
                        memberId, page.stream().map(CourseCardRow::courseId).toList()));

        List<CourseCardResponse> cards = page.stream()
                .map(row -> CourseCardResponse.of(row, likedCourseIds.contains(row.courseId())))
                .toList();

        String nextCursor = hasNext ? toCursor(sort, page.getLast()).encode() : null;
        return new CourseFeedResponse(cards, nextCursor, hasNext);
    }

    /**
     * 코스 상세: 공개 코스이거나 본인 코스일 때만 조회 (그 외에는 존재 여부를 숨기기 위해 NOT_FOUND)
     */
    public CourseDetailResponse getDetail(Long memberId, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .filter(found -> found.getVisibility() == CourseVisibility.PUBLIC
                        || found.getAuthorId().equals(memberId))
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));

        String authorName = memberRepository.findById(course.getAuthorId())
                .map(Member::getName)
                .orElse(null);
        String authorDogName = dogRepository.findByMemberId(course.getAuthorId())
                .map(Dog::getName)
                .orElse(null);
        boolean liked = courseLikeRepository.existsById(new CourseLikeId(memberId, courseId));
        boolean mine = course.getAuthorId().equals(memberId);

        return CourseDetailResponse.of(course, authorName, authorDogName, liked, mine);
    }

    private FeedCursor toCursor(CourseSort sort, CourseCardRow last) {
        long key = switch (sort) {
            case POPULAR -> last.likeCount();
            case LATEST -> last.publishedAt().toEpochMilli();
        };
        return new FeedCursor(key, last.courseId());
    }
}
