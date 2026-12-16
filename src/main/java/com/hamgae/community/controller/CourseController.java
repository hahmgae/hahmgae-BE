package com.hamgae.community.controller;

import com.hamgae.community.dto.CourseDetailResponse;
import com.hamgae.community.dto.CourseFeedResponse;
import com.hamgae.community.dto.CourseLikeResponse;
import com.hamgae.community.dto.CourseSort;
import com.hamgae.community.service.CourseFeedService;
import com.hamgae.community.service.CourseLikeService;
import com.hamgae.global.auth.LoginMember;
import com.hamgae.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Footprint", description = "발자국 - 공유 코스 목록·상세·좋아요")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseFeedService courseFeedService;
    private final CourseLikeService courseLikeService;

    @Operation(
            summary = "공유 코스 목록",
            description = "공개 코스를 인기순(POPULAR) 또는 최신순(LATEST)으로 조회합니다. "
                    + "다음 페이지는 응답의 nextCursor를 cursor 파라미터로 넘기면 됩니다. (size 최대 50)"
    )
    @GetMapping
    public ApiResponse<CourseFeedResponse> getFeed(
            @LoginMember Long memberId,
            @RequestParam(defaultValue = "LATEST") CourseSort sort,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.success(courseFeedService.getFeed(memberId, sort, cursor, size));
    }

    @Operation(summary = "코스 상세", description = "공개 코스 또는 본인 코스만 조회할 수 있습니다. 그 외에는 404")
    @GetMapping("/{courseId}")
    public ApiResponse<CourseDetailResponse> getDetail(
            @LoginMember Long memberId,
            @PathVariable Long courseId
    ) {
        return ApiResponse.success(courseFeedService.getDetail(memberId, courseId));
    }

    @Operation(summary = "좋아요 등록", description = "공개 코스만 가능. 이미 누른 상태면 그대로 유지")
    @PutMapping("/{courseId}/like")
    public ApiResponse<CourseLikeResponse> like(
            @LoginMember Long memberId,
            @PathVariable Long courseId
    ) {
        return ApiResponse.success(courseLikeService.like(memberId, courseId));
    }

    @Operation(summary = "좋아요 취소", description = "누르지 않은 상태면 그대로 유지")
    @DeleteMapping("/{courseId}/like")
    public ApiResponse<CourseLikeResponse> unlike(
            @LoginMember Long memberId,
            @PathVariable Long courseId
    ) {
        return ApiResponse.success(courseLikeService.unlike(memberId, courseId));
    }
}
