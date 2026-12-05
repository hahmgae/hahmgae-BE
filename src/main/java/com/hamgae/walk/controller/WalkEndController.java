package com.hamgae.walk.controller;

import com.hamgae.global.response.ApiResponse;
import com.hamgae.walk.dto.WalkCompleteResponse;
import com.hamgae.walk.dto.WalkStateResponse;
import com.hamgae.walk.service.WalkEndService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "산책", description = "산책 세션 및 GPS 관련 API")
@RestController
@RequestMapping("/api/v1/walks")
@RequiredArgsConstructor
@Profile("walk-dev")
public class WalkEndController {

    private final WalkEndService walkEndService;

    @Value("${WALK_DEV_MEMBER_ID}")
    private Long memberId;

    @Operation(summary = "종료 확인 창 열기")
    @PostMapping("/{walkId}/end-confirm")
    public ResponseEntity<ApiResponse<WalkStateResponse>> openEndConfirm(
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

    @Operation(summary = "산책 종료 확정")
    @PostMapping("/{walkId}/complete")
    public ResponseEntity<ApiResponse<WalkCompleteResponse>> complete(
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