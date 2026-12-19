package com.hamgae.global.seed;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import com.hamgae.recommendation.entity.WalkType;
import com.hamgae.recommendation.repository.WalkTypeRepository;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * 서버 시작 시 도봉구 시드 코스를 geojson 파일과 맞춥니다.
 *
 * - resources/seed/courses/*.geojson 파일의 코스를 시스템 계정 이름으로 PUBLIC 코스로 저장
 * - 시스템 계정이 작성한 같은 이름의 코스가 이미 있으면 새로 만들지 않고
 *   경로 좌표·거리·예상 시간·산책 유형만 갱신 → 코스 ID, 좋아요, 별점, 산책 기록이 그대로 유지됨
 * - 내용이 같으면 아무것도 바꾸지 않음
 * - geojson에서 빠진 시드 코스는 지우지 않음 (좋아요·별점이 연결돼 있을 수 있어서)
 * - Course 엔티티(산책 파트)는 수정하지 않고, 갱신은 JPQL로 처리
 * - WalkTypeSeeder(ApplicationRunner)가 산책 유형을 넣은 뒤 실행되도록 ApplicationReadyEvent에서 동작
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CourseSeeder {

    static final String SYSTEM_LOGIN_ID = "hamgae-system";
    static final String SYSTEM_NAME = "함개";
    // BCrypt 형식이 아니라서 어떤 비밀번호로도 로그인되지 않음
    static final String DISABLED_PASSWORD = "!login-disabled";

    private static final String SEED_LOCATION = "classpath:seed/courses/*.geojson";

    private final MemberRepository memberRepository;
    private final CourseRepository courseRepository;
    private final WalkTypeRepository walkTypeRepository;
    private final EntityManager entityManager;
    private final ObjectMapper objectMapper;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() throws IOException {
        List<SeedCourse> seeds = loadSeeds();
        if (seeds.isEmpty()) {
            return;
        }

        Long systemId = memberRepository.findByLoginId(SYSTEM_LOGIN_ID)
                .orElseGet(() -> memberRepository.save(
                        Member.create(SYSTEM_LOGIN_ID, DISABLED_PASSWORD, SYSTEM_NAME)))
                .getId();

        Map<String, Long> walkTypeIds = walkTypeRepository.findAll().stream()
                .collect(Collectors.toMap(WalkType::getCode, WalkType::getId));
        Map<String, ExistingCourse> existing = findSystemCourses(systemId);

        int created = 0;
        int updated = 0;
        int unchanged = 0;

        for (SeedCourse seed : seeds) {
            Long walkTypeId = walkTypeIds.get(seed.walkTypeCode());
            if (walkTypeId == null) {
                log.warn("'{}' 코스의 산책 유형 '{}'을 찾을 수 없어 유형 없이 등록합니다.",
                        seed.name(), seed.walkTypeCode());
            }

            ExistingCourse current = existing.get(seed.name());
            if (current == null) {
                createCourse(systemId, seed, walkTypeId);
                created++;
            } else if (isSame(current, seed, walkTypeId)) {
                unchanged++;
            } else {
                updateCourse(current.id(), seed, walkTypeId);
                updated++;
            }
        }

        log.info("시드 코스 동기화: 신규 {}개, 갱신 {}개, 변경 없음 {}개", created, updated, unchanged);
    }

    private List<SeedCourse> loadSeeds() throws IOException {
        Resource[] files = new PathMatchingResourcePatternResolver().getResources(SEED_LOCATION);

        List<SeedCourse> seeds = new ArrayList<>();
        for (Resource file : files) {
            try (InputStream in = file.getInputStream()) {
                seeds.addAll(SeedCourseParser.parse(objectMapper, in));
            }
        }

        // 코스 이름이 기존 코스를 찾는 키라서 중복되면 안 됨
        Set<String> names = new HashSet<>();
        for (SeedCourse seed : seeds) {
            if (!names.add(seed.name())) {
                throw new IllegalStateException("시드 코스 이름이 중복됩니다: " + seed.name());
            }
        }
        return seeds;
    }

    // 엔티티 대신 값만 조회 (뒤에서 JPQL로 갱신하므로 영속성 컨텍스트에 올리지 않음)
    private Map<String, ExistingCourse> findSystemCourses(Long systemId) {
        List<Object[]> rows = entityManager.createQuery("""
                        select c.id, c.name, c.distanceM, c.expectedDurationS, c.walkTypeId
                        from Course c
                        where c.authorId = :authorId
                        """, Object[].class)
                .setParameter("authorId", systemId)
                .getResultList();

        Map<String, ExistingCourse> courses = new HashMap<>();
        for (Object[] row : rows) {
            ExistingCourse course = new ExistingCourse(
                    (Long) row[0], (String) row[1], (BigDecimal) row[2], (Long) row[3], (Long) row[4]);
            courses.putIfAbsent(course.name(), course);
        }
        return courses;
    }

    private boolean isSame(ExistingCourse current, SeedCourse seed, Long walkTypeId) {
        if (current.distanceM().compareTo(seed.distanceM()) != 0
                || current.expectedDurationS() != seed.durationS()
                || !Objects.equals(current.walkTypeId(), walkTypeId)) {
            return false;
        }

        List<Object[]> stored = entityManager.createQuery("""
                        select p.latitude, p.longitude
                        from CoursePoint p
                        where p.id.courseId = :courseId
                        order by p.id.seq
                        """, Object[].class)
                .setParameter("courseId", current.id())
                .getResultList();

        return SeedPath.samePath(seed.points(), stored);
    }

    private void createCourse(Long authorId, SeedCourse seed, Long walkTypeId) {
        Course course = courseRepository.save(Course.create(
                authorId,
                null,                    // 시드 코스는 원본 산책 없음
                walkTypeId,
                seed.name(),
                true,                    // PUBLIC
                seed.distanceM(),
                seed.durationS() * 1000,
                Instant.now()
        ));
        persistPoints(course.getId(), seed.points());
    }

    private void updateCourse(Long courseId, SeedCourse seed, Long walkTypeId) {
        entityManager.createQuery("delete from CoursePoint p where p.id.courseId = :courseId")
                .setParameter("courseId", courseId)
                .executeUpdate();

        entityManager.createQuery("""
                        update Course c
                        set c.distanceM = :distanceM,
                            c.expectedDurationS = :durationS,
                            c.walkTypeId = :walkTypeId
                        where c.id = :courseId
                        """)
                .setParameter("distanceM", seed.distanceM())
                .setParameter("durationS", seed.durationS())
                .setParameter("walkTypeId", walkTypeId)
                .setParameter("courseId", courseId)
                .executeUpdate();

        persistPoints(courseId, seed.points());
        log.info("시드 코스 '{}'(id={})의 경로를 갱신했습니다. (좌표 {}개)",
                seed.name(), courseId, seed.points().size());
    }

    // 복합키를 직접 지정하므로 merge 조회 없이 persist (산책 결과 저장과 같은 방식)
    private void persistPoints(Long courseId, List<SeedCourse.Point> points) {
        for (int seq = 0; seq < points.size(); seq++) {
            SeedCourse.Point point = points.get(seq);
            entityManager.persist(CoursePoint.create(
                    courseId,
                    seq,
                    SeedPath.SINGLE_SEGMENT,
                    SeedPath.scale(point.latitude()),
                    SeedPath.scale(point.longitude())
            ));
        }
    }

    private record ExistingCourse(
            Long id,
            String name,
            BigDecimal distanceM,
            long expectedDurationS,
            Long walkTypeId
    ) {
    }
}
