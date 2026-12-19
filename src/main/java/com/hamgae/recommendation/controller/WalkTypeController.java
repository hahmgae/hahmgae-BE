package com.hamgae.recommendation.controller;

import com.hamgae.global.response.ApiResponse;
import com.hamgae.recommendation.dto.RecommendedCourseResponse;
import com.hamgae.recommendation.dto.WalkTypeListResponse;
import com.hamgae.recommendation.service.RecommendationService;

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

    private final RecommendationService recommendationService;

    @Operation(
            summary = "산책 유형 카드",
            description = "유형별 추천 코스를 포함합니다. 카드 선택 시 recommendedCourse.courseId를 그대로 사용합니다. "
                    + "expectedDurationS(초)와 expectedDistanceM(m)는 해당 코스의 값입니다. "
                    + "유효한 코스가 2개 이상이면 hasOtherCourse가 true입니다. "
                    + "비활성 유형 또는 추천 후보가 없으면 추천 코스와 시간·거리는 null입니다."
    )
    @GetMapping
    public ResponseEntity<ApiResponse<WalkTypeListResponse>> getWalkTypes() {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "OK",
                        "성공",
                        recommendationService.getWalkTypes()
                )
        );
    }

    @Operation(
            summary = "대표 코스 추천",
            description = "유형의 공개 코스 중 1개를 무작위로 추천합니다. "
                    + "다시 추천은 excludeCourseId에 처음 코스를 넣어 한 번 더 호출합니다. "
                    + "유일한 후보가 기존 코스이면 같은 코스를 200으로 반환합니다. "
                    + "hasOtherCourse는 반환한 코스 외에 유효한 후보가 있는지 나타냅니다. "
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
