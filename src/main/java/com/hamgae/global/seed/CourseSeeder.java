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
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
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
 * 서버 시작 시 도봉구 시드 코스를 넣습니다.
 *
 * - resources/seed/courses/*.geojson 파일의 코스를 시스템 계정 이름으로 PUBLIC 코스로 저장
 * - 시스템 계정이 이미 있으면 아무것도 하지 않음 (다시 넣으려면 시스템 계정과 시드 코스를 지우고 재시작)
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
    private static final int SINGLE_SEGMENT = 1;

    private final MemberRepository memberRepository;
    private final CourseRepository courseRepository;
    private final WalkTypeRepository walkTypeRepository;
    private final EntityManager entityManager;
    private final ObjectMapper objectMapper;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() throws IOException {
        if (memberRepository.existsByLoginId(SYSTEM_LOGIN_ID)) {
            return;
        }

        Resource[] files = new PathMatchingResourcePatternResolver().getResources(SEED_LOCATION);
        if (files.length == 0) {
            return;
        }

        Map<String, Long> walkTypeIds = walkTypeRepository.findAll().stream()
                .collect(Collectors.toMap(WalkType::getCode, WalkType::getId));

        Member system = memberRepository.save(
                Member.create(SYSTEM_LOGIN_ID, DISABLED_PASSWORD, SYSTEM_NAME));

        int saved = 0;
        for (Resource file : files) {
            try (InputStream in = file.getInputStream()) {
                for (SeedCourse seed : SeedCourseParser.parse(objectMapper, in)) {
                    saveCourse(system.getId(), seed, walkTypeIds);
                    saved++;
                }
            }
        }

        log.info("시드 코스 {}개를 등록했습니다.", saved);
    }

    private void saveCourse(Long authorId, SeedCourse seed, Map<String, Long> walkTypeIds) {
        Long walkTypeId = walkTypeIds.get(seed.walkTypeCode());
        if (walkTypeId == null) {
            log.warn("'{}' 코스의 산책 유형 '{}'을 찾을 수 없어 유형 없이 등록합니다.",
                    seed.name(), seed.walkTypeCode());
        }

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

        // 복합키를 직접 지정하므로 merge 조회 없이 persist (산책 결과 저장과 같은 방식)
        List<SeedCourse.Point> points = seed.points();
        for (int seq = 0; seq < points.size(); seq++) {
            SeedCourse.Point point = points.get(seq);
            entityManager.persist(CoursePoint.create(
                    course.getId(),
                    seq,
                    SINGLE_SEGMENT,
                    BigDecimal.valueOf(point.latitude()).setScale(6, RoundingMode.HALF_UP),
                    BigDecimal.valueOf(point.longitude()).setScale(6, RoundingMode.HALF_UP)
            ));
        }
    }
}
