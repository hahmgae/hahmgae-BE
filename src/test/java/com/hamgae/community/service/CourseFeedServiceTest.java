package com.hamgae.community.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.hamgae.community.dto.CourseCardRow;
import com.hamgae.community.dto.CourseDetailResponse;
import com.hamgae.community.dto.CourseFeedResponse;
import com.hamgae.community.dto.CourseSort;
import com.hamgae.community.entity.CourseLikeId;
import com.hamgae.community.repository.CourseFeedRepository;
import com.hamgae.community.repository.CourseLikeRepository;
import com.hamgae.course.entity.Course;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CourseFeedServiceTest {

    private static final Long ME = 1L;
    private static final Long OTHER = 2L;

    @Mock
    private CourseFeedRepository courseFeedRepository;

    @Mock
    private CourseLikeRepository courseLikeRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private DogRepository dogRepository;

    @InjectMocks
    private CourseFeedService courseFeedService;

    private static CourseCardRow row(long id, int likeCount) {
        return new CourseCardRow(id, "코스" + id, null, 1800, BigDecimal.valueOf(1200), likeCount,
                null, Instant.ofEpochMilli(1_000_000L + id), "작성자", "콩이");
    }

    private static Course course(Long id, Long authorId, boolean isPublic) {
        Course course = Course.create(authorId, 100L + id, null, "도봉 산책길", isPublic,
                BigDecimal.valueOf(1500), 1_800_000, Instant.now());
        ReflectionTestUtils.setField(course, "id", id);
        return course;
    }

    @Nested
    class 목록 {

        @Test
        void 다음_페이지가_있으면_size만큼_자르고_커서를_만든다() {
            given(courseFeedRepository.findPopularFirstPage(any(Pageable.class)))
                    .willReturn(List.of(row(3, 10), row(2, 5), row(1, 5)));
            given(courseLikeRepository.findLikedCourseIds(eq(ME), anyCollection()))
                    .willReturn(List.of(2L));

            CourseFeedResponse result = courseFeedService.getFeed(ME, CourseSort.POPULAR, null, 2);

            assertThat(result.courses()).hasSize(2);
            assertThat(result.hasNext()).isTrue();
            assertThat(result.courses().get(1).liked()).isTrue();
            assertThat(result.courses().get(0).authorDogName()).isEqualTo("콩이");
            assertThat(FeedCursor.decode(result.nextCursor())).isEqualTo(new FeedCursor(5, 2));
        }

        @Test
        void 마지막_페이지면_커서가_없다() {
            given(courseFeedRepository.findLatestFirstPage(any(Pageable.class)))
                    .willReturn(List.of(row(1, 0)));
            given(courseLikeRepository.findLikedCourseIds(eq(ME), anyCollection()))
                    .willReturn(List.of());

            CourseFeedResponse result = courseFeedService.getFeed(ME, CourseSort.LATEST, null, 20);

            assertThat(result.hasNext()).isFalse();
            assertThat(result.nextCursor()).isNull();
        }
    }

    @Nested
    class 상세 {

        @Test
        void 다른_사람의_공개_코스는_조회된다() {
            given(courseRepository.findById(10L)).willReturn(Optional.of(course(10L, OTHER, true)));
            given(memberRepository.findById(OTHER))
                    .willReturn(Optional.of(Member.create("other", "hashed", "다른사람")));
            given(dogRepository.findByMemberId(OTHER))
                    .willReturn(Optional.of(Dog.create(OTHER, "콩이", DogSize.MEDIUM)));
            given(courseLikeRepository.existsById(new CourseLikeId(ME, 10L))).willReturn(false);

            CourseDetailResponse result = courseFeedService.getDetail(ME, 10L);

            assertThat(result.authorName()).isEqualTo("다른사람");
            assertThat(result.authorDogName()).isEqualTo("콩이");
            assertThat(result.mine()).isFalse();
        }

        @Test
        void 작성자_반려견이_없으면_반려견_이름은_null() {
            given(courseRepository.findById(10L)).willReturn(Optional.of(course(10L, OTHER, true)));
            given(memberRepository.findById(OTHER))
                    .willReturn(Optional.of(Member.create("hamgae-system", "hashed", "함개")));
            given(dogRepository.findByMemberId(OTHER)).willReturn(Optional.empty());
            given(courseLikeRepository.existsById(new CourseLikeId(ME, 10L))).willReturn(false);

            CourseDetailResponse result = courseFeedService.getDetail(ME, 10L);

            assertThat(result.authorName()).isEqualTo("함개");
            assertThat(result.authorDogName()).isNull();
        }

        @Test
        void 내_비공개_코스는_조회된다() {
            given(courseRepository.findById(10L)).willReturn(Optional.of(course(10L, ME, false)));
            given(memberRepository.findById(ME))
                    .willReturn(Optional.of(Member.create("me", "hashed", "나")));
            given(dogRepository.findByMemberId(ME))
                    .willReturn(Optional.of(Dog.create(ME, "보리", DogSize.SMALL)));
            given(courseLikeRepository.existsById(new CourseLikeId(ME, 10L))).willReturn(false);

            CourseDetailResponse result = courseFeedService.getDetail(ME, 10L);

            assertThat(result.mine()).isTrue();
        }

        @Test
        void 다른_사람의_비공개_코스는_NOT_FOUND() {
            given(courseRepository.findById(10L)).willReturn(Optional.of(course(10L, OTHER, false)));

            assertThatThrownBy(() -> courseFeedService.getDetail(ME, 10L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.NOT_FOUND);
        }
    }
}
