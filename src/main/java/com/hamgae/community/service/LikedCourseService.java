package com.hamgae.community.service;

import com.hamgae.community.dto.CourseCardResponse;
import com.hamgae.community.dto.CourseFeedResponse;
import com.hamgae.community.dto.LikedCourseRow;
import com.hamgae.community.repository.LikedCourseRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LikedCourseService {

    static final int MAX_PAGE_SIZE = 50;

    private final LikedCourseRepository likedCourseRepository;

    /**
     * 내가 좋아한 코스 목록 (좋아요 누른 최신순, 커서 기반 페이지네이션)
     * 커서 key = 좋아요 누른 시각(epoch milli), id = 코스 id
     */
    public CourseFeedResponse getLikedCourses(Long memberId, String cursor, int size) {
        int pageSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        Pageable limitPlusOne = PageRequest.of(0, pageSize + 1);
        FeedCursor after = (cursor == null || cursor.isBlank()) ? null : FeedCursor.decode(cursor);

        List<LikedCourseRow> rows = after == null
                ? likedCourseRepository.findFirstPage(memberId, limitPlusOne)
                : likedCourseRepository.findAfter(
                        memberId, Instant.ofEpochMilli(after.key()), after.id(), limitPlusOne);

        boolean hasNext = rows.size() > pageSize;
        List<LikedCourseRow> page = hasNext ? rows.subList(0, pageSize) : rows;

        List<CourseCardResponse> cards = page.stream()
                .map(LikedCourseRow::toCard)
                .toList();

        String nextCursor = null;
        if (hasNext) {
            LikedCourseRow last = page.getLast();
            nextCursor = new FeedCursor(last.likedAt().toEpochMilli(), last.courseId()).encode();
        }
        return new CourseFeedResponse(cards, nextCursor, hasNext);
    }
}
