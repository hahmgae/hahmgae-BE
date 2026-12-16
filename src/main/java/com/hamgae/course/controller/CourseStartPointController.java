package com.hamgae.course.controller;

import com.hamgae.course.dto.StartPointResponse;
import com.hamgae.course.service.CourseStartPointService;
import com.hamgae.global.auth.LoginMember;
import com.hamgae.global.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@Tag(name = "코스 시작점", description = "코스 시작점 안내 API")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseStartPointController {

    private final CourseStartPointService courseStartPointService;

    @Operation(
            summary = "시작점 안내·도착 판정",
            description = "WGS84 현재 위치에서 시작점까지의 직선거리와 예상 시간을 반환합니다. "
                    + "시간은 직선거리와 보행 속도 1.2m/s로 추정하며 실제 도보 경로 기준이 아닙니다. "
                    + "도착 여부는 반올림 전 직선거리 20m 이하를 기준으로 합니다. "
                    + "코스가 없거나 타인의 비공개 코스이면 404, 시작점이 없으면 422를 반환합니다."
    )
    @GetMapping("/{courseId}/start-point")
    public ApiResponse<StartPointResponse> estimate(
            @LoginMember Long memberId,
            @PathVariable("courseId") Long courseId,
            @Parameter(description = "현재 위도 (-90 ~ 90)", example = "37.645000")
            @RequestParam("latitude") double latitude,
            @Parameter(description = "현재 경도 (-180 ~ 180)", example = "127.016000")
            @RequestParam("longitude") double longitude
    ) {
        return ApiResponse.success(
                courseStartPointService.estimate(memberId, courseId, latitude, longitude)
        );
    }
}
