package com.hamgae.walk.controller;

import com.hamgae.global.auth.LoginMember;
import com.hamgae.global.response.ApiResponse;
import com.hamgae.walk.dto.WalkCompleteResponse;
import com.hamgae.walk.dto.WalkStateResponse;
import com.hamgae.walk.service.WalkEndService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "산책", description = "산책 세션 및 GPS 관련 API")
@RestController
@RequestMapping("/api/v1/walks")
@RequiredArgsConstructor
public class WalkEndController {

    private final WalkEndService walkEndService;

    @Operation(summary = "종료 확인 창 열기")
    @PostMapping("/{walkId}/end-confirm")
    public ResponseEntity<ApiResponse<WalkStateResponse>> openEndConfirm(
            @LoginMember Long memberId,
            @PathVariable("walkId") Long walkId
    ) {
        WalkStateResponse response =
                walkEndService.openEndConfirm(
                        memberId,
                        walkId
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "OK",
                        "성공",
                        response
                )
        );
    }

    @Operation(summary = "종료 확인 취소")
    @PostMapping("/{walkId}/end-cancel")
    public ResponseEntity<ApiResponse<WalkStateResponse>> cancelEndConfirm(
            @LoginMember Long memberId,
            @PathVariable("walkId") Long walkId
    ) {
        WalkStateResponse response =
                walkEndService.cancelEndConfirm(
                        memberId,
                        walkId
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "OK",
                        "성공",
                        response
                )
        );
    }

    @Operation(summary = "산책 취소", description = "진행 중, 일시정지, 종료 확인 또는 결과 미저장 완료 산책을 취소합니다. "
            + "재취소도 200 CANCELED를 반환합니다. 미인증 401, 본인 산책이 아니거나 없으면 404, 코스나 별점이 연결되면 409입니다.")
    @PostMapping("/{walkId}/cancel")
    public ResponseEntity<ApiResponse<WalkStateResponse>> cancel(
            @LoginMember Long memberId,
            @PathVariable("walkId") Long walkId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", "성공",
                walkEndService.cancel(memberId, walkId)));
    }

    @Operation(summary = "산책 종료 확정")
    @PostMapping("/{walkId}/complete")
    public ResponseEntity<ApiResponse<WalkCompleteResponse>> complete(
            @LoginMember Long memberId,
            @PathVariable("walkId") Long walkId
    ) {
        WalkCompleteResponse response =
                walkEndService.complete(
                        memberId,
                        walkId
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "OK",
                        "성공",
                        response
                )
        );
    }
}