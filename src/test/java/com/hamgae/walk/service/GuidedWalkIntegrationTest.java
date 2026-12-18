package com.hamgae.walk.service;

import com.hamgae.community.dto.CourseRatingRequest;
import com.hamgae.community.service.CourseRatingService;
import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.entity.CourseVisibility;
import com.hamgae.course.repository.CoursePointRepository;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.course.service.CourseRouteService;
import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import com.hamgae.walk.dto.WalkGpsRequest;
import com.hamgae.walk.dto.WalkStartRequest;
import com.hamgae.walk.entity.WalkMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class GuidedWalkIntegrationTest {

    @Autowired private WalkService walks;
    @Autowired private WalkGpsService gps;
    @Autowired private WalkEndService end;
    @Autowired private CourseRatingService ratings;
    @Autowired private CourseRouteService routes;
    @Autowired private MemberRepository members;
    @Autowired private DogRepository dogs;
    @Autowired private CourseRepository courses;
    @Autowired private CoursePointRepository points;

    private Instant recordedAt;
    private Long owner;
    private Long courseId;
    private Long dogId;

    @BeforeEach
    void setup() {
        owner = members.save(Member.create(UUID.randomUUID().toString(), "test", "회원")).getId();
        dogId = dogs.save(Dog.create(owner, "강아지", DogSize.SMALL)).getId();
        courseId = courses.save(Course.create(owner, null, null, "비공개", false,
                BigDecimal.valueOf(111), 90000L, Instant.now())).getId();
        points.save(CoursePoint.create(courseId, 9, 1, BigDecimal.valueOf(37.001), BigDecimal.ZERO));
        points.save(CoursePoint.create(courseId, 3, 1, BigDecimal.valueOf(37), BigDecimal.ZERO));
    }

    private WalkStartRequest request(Double lat) {
        return new WalkStartRequest(dogId, WalkMode.COURSE_GUIDED, null, courseId,
                null, lat == null ? null : new WalkStartRequest.Position(lat, 0.0));
    }

    @Test
    @DisplayName("비공개 코스 경로와 시작은 작성자에게만 허용한다")
    void access() {
        assertThat(routes.route(owner, courseId).points()).extracting("seq").containsExactly(3, 9);
        assertThatThrownBy(() -> routes.route(owner + 1, courseId))
                .isInstanceOf(CustomException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
        assertThatThrownBy(() -> walks.start(owner + 1, request(37.0)))
                .isInstanceOf(CustomException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    @DisplayName("사용하지 않는 recommendationId를 보내면 산책 시작을 거절한다")
    void rejectRecommendationId() {
        var request = new WalkStartRequest(dogId, WalkMode.GENERAL, null, null, "legacy", null);
        assertThatThrownBy(() -> walks.start(owner, request))
                .isInstanceOf(CustomException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("시작 위치가 없거나 20m 밖이면 산책을 시작하지 않는다")
    void requireArrival() {
        assertThatThrownBy(() -> walks.start(owner, request(null)))
                .isInstanceOf(CustomException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_REQUEST);
        assertThatThrownBy(() -> walks.start(owner, request(37.000181)))
                .isInstanceOf(CustomException.class).extracting("errorCode")
                .isEqualTo(ErrorCode.COURSE_START_POINT_TOO_FAR);
    }

    private WalkGpsRequest.Point point(int seq, int segment, double lat, int accuracy) {
        return new WalkGpsRequest.Point(seq, segment, recordedAt.plusSeconds(seq * 7L),
                BigDecimal.valueOf(lat), BigDecimal.ZERO, BigDecimal.valueOf(accuracy));
    }

    @Test
    @DisplayName("오차와 중복을 제외하고 재개한 뒤에도 진행을 유지하며 완료 시 별점을 등록한다")
    void guidedWalk() {
        var start = walks.start(owner, request(37.00017));
        recordedAt = start.startedAt().minusSeconds(21);
        Long id = start.walkId();
        assertThat(start.progress().followedCourseId()).isEqualTo(courseId);
        assertThat(start.progress().progressPercent()).isZero();
        var upload = new WalkGpsRequest(List.of(point(0, 1, 37, 3),
                point(1, 1, 37.0005, 3), point(2, 1, 37.001, 31), point(3, 1, 38, 3)));
        var halfway = gps.uploadPoints(owner, id, upload).progress();
        assertThat(halfway.progressPercent()).isEqualByComparingTo("50");
        assertThat(gps.uploadPoints(owner, id, upload).progress()).isEqualTo(halfway);
        walks.pause(owner, id);
        assertThat(walks.getWalk(owner, id).progress()).isEqualTo(halfway);
        var resumed = walks.resume(owner, id);
        assertThat(walks.getWalk(owner, id).progress()).isEqualTo(halfway);
        var anchor = new WalkGpsRequest(List.of(point(4, resumed.segmentNo(), 37.0005, 4)));
        assertThat(gps.uploadPoints(owner, id, anchor).progress()).isEqualTo(halfway);
        var finish = new WalkGpsRequest(List.of(point(5, resumed.segmentNo(), 37.001, 4)));
        assertThat(gps.uploadPoints(owner, id, finish).progress().remainingDistanceM()).isZero();
        end.openEndConfirm(owner, id);
        end.complete(owner, id);
        assertThat(ratings.rate(owner, courseId, new CourseRatingRequest(id, 5)).score()).isEqualTo(5);
    }

    @Test
    @DisplayName("구간 시작 30초 전 기록과 기기 시계가 빠른 기록은 허용한다")
    void clockSkew() {
        var start = walks.start(owner, request(37.0));
        recordedAt = start.startedAt().minusSeconds(30);
        Long id = start.walkId();
        gps.uploadPoints(owner, id, new WalkGpsRequest(List.of(point(0, 1, 37, 3))));
        recordedAt = start.startedAt().plusSeconds(23);
        assertThat(gps.uploadPoints(owner, id, new WalkGpsRequest(List.of(point(1, 1, 37, 3))))
                .acceptedCount()).isOne();
    }

    @Test
    @DisplayName("허용 범위를 벗어난 과거와 미래 GPS는 거절한다")
    void unrelatedTimestamps() {
        var start = walks.start(owner, request(37.0));
        Long id = start.walkId();
        for (int offset : List.of(-31, 120)) {
            recordedAt = start.startedAt().plusSeconds(offset);
            var upload = new WalkGpsRequest(List.of(point(0, 1, 37, 3)));
            assertThatThrownBy(() -> gps.uploadPoints(owner, id, upload))
                    .isInstanceOf(CustomException.class).extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Test
    @DisplayName("재개 후 직전 구간보다 이른 GPS는 거절하고 기존 기록 재전송은 허용한다")
    void reversedAfterResume() {
        var start = walks.start(owner, request(37.0));
        Long id = start.walkId();
        recordedAt = start.startedAt();
        var first = new WalkGpsRequest(List.of(point(0, 1, 37, 3)));
        gps.uploadPoints(owner, id, first);
        walks.pause(owner, id);
        walks.resume(owner, id);
        assertThat(gps.uploadPoints(owner, id, first).duplicateCount()).isOne();
        recordedAt = start.startedAt().minusSeconds(8);
        var reversed = new WalkGpsRequest(List.of(point(1, 2, 37, 3)));
        assertThatThrownBy(() -> gps.uploadPoints(owner, id, reversed))
                .isInstanceOf(CustomException.class).extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("추천 후보에서 기존 0m 코스만 제외하고 짧은 양수 거리도 허용한다")
    void recommendPositiveDistance() {
        var zero = courses.save(Course.create(owner, null, 1L, "정지", true,
                BigDecimal.ZERO, 0L, Instant.now()));
        var shortCourse = courses.save(Course.create(owner, null, 1L, "짧은 길", true,
                new BigDecimal("0.01"), 1000L, Instant.now()));
        assertThat(courses.findIdsByWalkTypeIdAndVisibility(1L, CourseVisibility.PUBLIC))
                .contains(shortCourse.getId()).doesNotContain(zero.getId());
    }
}
