package com.hamgae.course.controller;

import com.hamgae.course.entity.Course;
import com.hamgae.course.entity.CoursePoint;
import com.hamgae.course.repository.CoursePointRepository;
import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.jwt.JwtProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseStartPointControllerTest {

    private static final String PATH = "/api/v1/courses/{courseId}/start-point";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private CoursePointRepository points;

    @Test
    @DisplayName("인증 없이 시작점을 조회할 수 없다")
    void unauthorized() throws Exception {
        mvc.perform(get(PATH, 1).param("latitude", "0").param("longitude", "0"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("좌표 누락 및 형식 오류는 공통 400 응답으로 반환한다")
    void invalidRequest() throws Exception {
        for (String query : new String[]{"?latitude=0", "?longitude=0", "?latitude=x&longitude=0"}) {
            mvc.perform(get(PATH + query, 1)
                            .header("Authorization", "Bearer " + jwtProvider.createAccessToken(1L)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Test
    @DisplayName("JWT 회원으로 비공개 접근을 검증하고 시작점이 일치하면 0m, 0초를 반환한다")
    void privateCourse() throws Exception {
        Long id = courses.save(Course.create(1L, null, null, "테스트", false,
                BigDecimal.ZERO, 0L, Instant.now())).getId();
        String path = PATH + "?latitude=0&longitude=0";
        String owner = "Bearer " + jwtProvider.createAccessToken(1L);

        mvc.perform(get(path, id).header("Authorization", "Bearer " + jwtProvider.createAccessToken(2L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get(path, id).header("Authorization", owner))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("COURSE_START_POINT_NOT_FOUND"));

        points.save(CoursePoint.create(id, 3, 1, BigDecimal.ZERO, BigDecimal.ZERO));
        mvc.perform(get(path, id).header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.courseId").isNumber())
                .andExpect(jsonPath("$.data.courseId").value(id))
                .andExpect(jsonPath("$.data.distanceM").value(0))
                .andExpect(jsonPath("$.data.walkingDurationS").value(0))
                .andExpect(jsonPath("$.data.arrived").value(true));
    }
}
