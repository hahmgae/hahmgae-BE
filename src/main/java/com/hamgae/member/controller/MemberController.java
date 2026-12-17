package com.hamgae.member.controller;

import com.hamgae.dog.dto.DogResponse;
import com.hamgae.dog.dto.DogUpdateRequest;
import com.hamgae.dog.service.DogService;
import com.hamgae.global.auth.LoginMember;
import com.hamgae.global.response.ApiResponse;
import com.hamgae.member.dto.MyPageResponse;
import com.hamgae.member.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Member", description = "마이페이지")
@RestController
@RequestMapping("/api/v1/members/me")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;
    private final DogService dogService;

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
}
