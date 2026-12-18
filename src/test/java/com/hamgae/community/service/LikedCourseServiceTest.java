package com.hamgae.community.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.hamgae.community.dto.CourseFeedResponse;
import com.hamgae.community.dto.LikedCourseRow;
import com.hamgae.community.repository.LikedCourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class LikedCourseServiceTest {

    private static final Long ME = 1L;

    @Mock
    private LikedCourseRepository likedCourseRepository;

    @InjectMocks
    private LikedCourseService likedCourseService;

    private static LikedCourseRow row(long id, long likedAtMilli) {
        return new LikedCourseRow(id, "코스" + id, null, 1800, BigDecimal.valueOf(1200), 3,
                null, Instant.ofEpochMilli(1_000L), "작성자", "콩이", Instant.ofEpochMilli(likedAtMilli));
    }

    @Test
    void 다음_페이지가_있으면_size만큼_자르고_좋아요_시각으로_커서를_만든다() {
        given(likedCourseRepository.findFirstPage(eq(ME), any(Pageable.class)))
                .willReturn(List.of(row(5, 3000), row(9, 2000), row(2, 1000)));

        CourseFeedResponse result = likedCourseService.getLikedCourses(ME, null, 2);

        assertThat(result.courses()).hasSize(2);
        assertThat(result.courses()).extracting("courseId").containsExactly(5L, 9L);
        assertThat(result.courses()).allMatch(card -> card.liked());
        assertThat(result.hasNext()).isTrue();
        assertThat(FeedCursor.decode(result.nextCursor())).isEqualTo(new FeedCursor(2000, 9));
    }

    @Test
    void 마지막_페이지면_커서가_없다() {
        given(likedCourseRepository.findFirstPage(eq(ME), any(Pageable.class)))
                .willReturn(List.of(row(5, 3000)));

        CourseFeedResponse result = likedCourseService.getLikedCourses(ME, null, 20);

        assertThat(result.hasNext()).isFalse();
        assertThat(result.nextCursor()).isNull();
    }

    @Test
    void 좋아요한_코스가_없으면_빈_목록() {
        given(likedCourseRepository.findFirstPage(eq(ME), any(Pageable.class)))
                .willReturn(List.of());

        CourseFeedResponse result = likedCourseService.getLikedCourses(ME, null, 20);

        assertThat(result.courses()).isEmpty();
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    void 커서가_있으면_그_다음부터_조회한다() {
        String cursor = new FeedCursor(2000, 9).encode();
        given(likedCourseRepository.findAfter(
                eq(ME), eq(Instant.ofEpochMilli(2000)), eq(9L), any(Pageable.class)))
                .willReturn(List.of(row(2, 1000)));

        CourseFeedResponse result = likedCourseService.getLikedCourses(ME, cursor, 20);

        assertThat(result.courses()).extracting("courseId").containsExactly(2L);
    }

    @Test
    void size는_1에서_50_사이로_맞추고_하나_더_조회한다() {
        given(likedCourseRepository.findFirstPage(eq(ME), any(Pageable.class)))
                .willReturn(List.of());

        likedCourseService.getLikedCourses(ME, null, 999);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(likedCourseRepository).findFirstPage(eq(ME), pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(LikedCourseService.MAX_PAGE_SIZE + 1);
    }

    @Test
    void 잘못된_커서는_INVALID_REQUEST() {
        assertThatThrownBy(() -> likedCourseService.getLikedCourses(ME, "!!잘못된커서", 20))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }
}
