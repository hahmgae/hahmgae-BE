package com.hamgae.member.controller;

import com.hamgae.community.dto.CourseFeedResponse;
import com.hamgae.community.service.LikedCourseService;
import com.hamgae.dog.dto.DogResponse;
import com.hamgae.dog.dto.DogUpdateRequest;
import com.hamgae.dog.service.DogService;
import com.hamgae.global.auth.LoginMember;
import com.hamgae.global.response.ApiResponse;
import com.hamgae.member.dto.MyPageResponse;
import com.hamgae.member.dto.WalkStatsResponse;
import com.hamgae.member.service.MemberService;
import com.hamgae.member.service.WalkStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Member", description = "마이페이지")
@RestController
@RequestMapping("/api/v1/members/me")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;
    private final DogService dogService;
    private final LikedCourseService likedCourseService;
    private final WalkStatsService walkStatsService;

    @Operation(summary = "마이페이지 조회", description = "회원 이름과 반려견 정보(이름, 크기)를 반환합니다.")
    @GetMapping
    public ApiResponse<MyPageResponse> getMyPage(@LoginMember Long memberId) {
        return ApiResponse.success(memberService.getMyPage(memberId));
    }

    @Operation(summary = "반려견 정보 수정", description = "반려견 이름과 크기를 수정하고 변경된 정보를 반환합니다.")
    @PatchMapping("/dog")
    public ApiResponse<DogResponse> updateMyDog(
            @LoginMember Long memberId,
            @RequestBody @Valid DogUpdateRequest request
    ) {
        return ApiResponse.success(dogService.updateMyDog(memberId, request));
    }

    @Operation(
            summary = "내가 좋아한 발자국길 목록",
            description = "좋아요를 누른 코스를 최근에 누른 순서로 조회합니다. "
                    + "좋아요 후 비공개로 바뀐 다른 사람의 코스는 제외됩니다. "
                    + "다음 페이지는 응답의 nextCursor를 cursor 파라미터로 넘기면 됩니다. (size 최대 50)"
    )
    @GetMapping("/liked-courses")
    public ApiResponse<CourseFeedResponse> getLikedCourses(
            @LoginMember Long memberId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.success(likedCourseService.getLikedCourses(memberId, cursor, size));
    }

    @Operation(
            summary = "산책 기록 통계",
            description = "이동 거리가 0m를 초과하는 완료 산책의 총 횟수, 총 거리(m), 총 시간(초)을 반환합니다. "
                    + "진행 중·일시정지 산책은 제외하고, 시간은 일시정지 시간을 뺀 실제 산책 시간입니다."
    )
    @GetMapping("/walk-stats")
    public ApiResponse<WalkStatsResponse> getWalkStats(@LoginMember Long memberId) {
        return ApiResponse.success(walkStatsService.getWalkStats(memberId));
    }
}
