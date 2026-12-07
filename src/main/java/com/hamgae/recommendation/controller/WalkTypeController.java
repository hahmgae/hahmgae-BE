package com.hamgae.recommendation.controller;

import com.hamgae.global.response.ApiResponse;
import com.hamgae.recommendation.dto.RecommendedCourseResponse;
import com.hamgae.recommendation.dto.WalkTypeListResponse;
import com.hamgae.recommendation.service.RecommendationService;
import com.hamgae.recommendation.service.WalkTypeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "멍지도", description = "산책 유형 카드 및 대표 코스 추천 API")
@RestController
@RequestMapping("/api/v1/walk-types")
@RequiredArgsConstructor
public class WalkTypeController {

    private final WalkTypeService walkTypeService;
    private final RecommendationService recommendationService;

    @Operation(
            summary = "산책 유형 카드",
            description = "available이 false인 유형은 카드만 보여주고 선택하면 '현재 지원하지 않는 기능입니다.'를 띄웁니다."
    )
    @GetMapping
    public ResponseEntity<ApiResponse<WalkTypeListResponse>> getWalkTypes() {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "OK",
                        "성공",
                        walkTypeService.getWalkTypes()
                )
        );
    }

    @Operation(
            summary = "대표 코스 추천",
            description = "유형의 공개 코스 중 1개를 무작위로 추천합니다. "
                    + "다시 추천은 excludeCourseId에 처음 코스를 넣어 한 번 더 호출합니다. "
                    + "유형이 없으면 404, 지원하지 않는 유형이거나 추천할 코스가 없으면 422"
    )
    @GetMapping("/{walkTypeId}/recommended-course")
    public ResponseEntity<ApiResponse<RecommendedCourseResponse>> recommend(
            @PathVariable("walkTypeId") Long walkTypeId,
            @RequestParam(value = "excludeCourseId", required = false)
            Long excludeCourseId
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "OK",
                        "성공",
                        recommendationService.recommend(
                                walkTypeId,
                                excludeCourseId
                        )
                )
        );
    }
}
