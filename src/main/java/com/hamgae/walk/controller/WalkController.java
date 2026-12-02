package com.hamgae.walk.controller;

import com.hamgae.global.response.ApiResponse;
import com.hamgae.walk.dto.*;
import com.hamgae.walk.service.WalkService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "산책", description = "산책 세션 및 GPS 관련 API")
@RestController
@RequestMapping("/api/v1/walks")
@RequiredArgsConstructor
@Profile("walk-dev")
public class WalkController {

    private final WalkService walkService;

    @Value("${WALK_DEV_MEMBER_ID}")
    private Long memberId;

    @Value("${WALK_DEV_DOG_ID}")
    private Long dogId;

    @Value("${WALK_DEV_DOG_NAME}")
    private String dogName;

    @Operation(summary = "산책 시작")
    @PostMapping
    public ResponseEntity<ApiResponse<WalkStartResponse>> startWalk(
            @Valid @RequestBody WalkStartRequest request
    ) {
        WalkStartResponse response =
                walkService.startGeneral(
                        memberId,
                        dogId,
                        dogName,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "WALK_CREATED",
                        "성공",
                        response
                ));
    }

    @Operation(summary = "산책 상태 및 결과 조회")
    @GetMapping("/{walkId}")
    public ResponseEntity<ApiResponse<WalkDetailResponse>> getWalk(
            @PathVariable("walkId") Long walkId
    ) {
        WalkDetailResponse response =
                walkService.getWalk(memberId, walkId);

        return ResponseEntity.ok(
                new ApiResponse<>(true, "OK", "성공", response)
        );
    }

    @Operation(summary = "산책 일시정지")
    @PostMapping("/{walkId}/pause")
    public ResponseEntity<ApiResponse<WalkStateResponse>> pause(
            @PathVariable("walkId") Long walkId
    ) {
        WalkStateResponse response =
                walkService.pause(memberId, walkId);

        return ResponseEntity.ok(
                new ApiResponse<>(true, "OK", "성공", response)
        );
    }

    @Operation(summary = "산책 재개")
    @PostMapping("/{walkId}/resume")
    public ResponseEntity<ApiResponse<WalkStateResponse>> resume(
            @PathVariable("walkId") Long walkId
    ) {
        WalkStateResponse response =
                walkService.resume(memberId, walkId);

        return ResponseEntity.ok(
                new ApiResponse<>(true, "OK", "성공", response)
        );
    }
}