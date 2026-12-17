package com.hamgae.community.controller;

import com.hamgae.community.dto.CourseRatingRequest;
import com.hamgae.community.dto.CourseRatingResponse;
import com.hamgae.community.service.CourseRatingService;
import com.hamgae.global.auth.LoginMember;
import com.hamgae.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Rating", description = "코스 별점")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseRatingController {

    private final CourseRatingService courseRatingService;

    @Operation(
            summary = "코스 별점 등록",
            description = "코스 따라 걷기를 완료한 뒤 별점(1~5)을 남깁니다. 같은 코스를 다시 평가하면 덮어씁니다. "
                    + "완료된 본인 세션이 아니면 404, 세션이 따라간 코스와 다르면 400 RATING_COURSE_MISMATCH"
    )
    @PutMapping("/{courseId}/rating")
    public ApiResponse<CourseRatingResponse> rate(
            @LoginMember Long memberId,
            @PathVariable Long courseId,
            @RequestBody @Valid CourseRatingRequest request
    ) {
        return ApiResponse.success(courseRatingService.rate(memberId, courseId, request));
    }
}
