package com.hamgae.course.controller;

import com.hamgae.course.dto.CourseRouteResponse;
import com.hamgae.course.service.CourseRouteService;
import com.hamgae.global.auth.LoginMember;
import com.hamgae.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "코스 경로")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseRouteController {

    private final CourseRouteService courseRouteService;

    @Operation(summary = "코스 경로 조회", description = "WGS84 좌표를 seq 순으로 반환합니다. "
            + "지도에는 같은 segmentNo의 좌표만 연결하세요.")
    @GetMapping("/{courseId}/route")
    public ApiResponse<CourseRouteResponse> route(
            @LoginMember Long memberId,
            @PathVariable("courseId") Long courseId
    ) {
        return ApiResponse.success(courseRouteService.route(memberId, courseId));
    }
}
