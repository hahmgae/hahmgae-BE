package com.hamgae.walk.controller;

import com.hamgae.global.auth.LoginMember;
import com.hamgae.global.response.ApiResponse;
import com.hamgae.walk.dto.*;
import com.hamgae.walk.service.WalkService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "산책", description = "산책 세션 및 GPS 관련 API")
@RestController
@RequestMapping("/api/v1/walks")
@RequiredArgsConstructor
public class WalkController {

    private final WalkService walkService;

    @Operation(summary = "산책 시작", description = "COURSE_GUIDED는 followedCourseId와 position(위도·경도)이 필수입니다. "
            + "시작점에서 20m를 초과하면 422, 접근할 수 없는 코스는 404입니다. "
            + "진행 정보는 COURSE_GUIDED에서만 제공합니다.")
    @PostMapping
    public ResponseEntity<ApiResponse<WalkStartResponse>> startWalk(
            @LoginMember Long memberId,
            @Valid @RequestBody WalkStartRequest request
    ) {
        WalkStartResponse response =
                walkService.start(
                        memberId,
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

    @Operation(summary = "미종료 산책 세션 조회",
            description = "본인의 RUNNING, PAUSED, END_CONFIRM 세션을 상태 변경 없이 조회합니다. "
                    + "없으면 200 OK와 data: null을 반환합니다. "
                    + "RUNNING일 때만 nextSeq와 segmentNo로 GPS 업로드를 이어갑니다.")
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<ActiveWalkResponse>> getActiveWalk(
            @LoginMember Long memberId
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(true, "OK", "성공", walkService.getActiveWalk(memberId))
        );
    }

    @Operation(summary = "산책 상태 및 결과 조회")
    @GetMapping("/{walkId}")
    public ResponseEntity<ApiResponse<WalkDetailResponse>> getWalk(
            @LoginMember Long memberId,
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
            @LoginMember Long memberId,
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
            @LoginMember Long memberId,
            @PathVariable("walkId") Long walkId
    ) {
        WalkStateResponse response =
                walkService.resume(memberId, walkId);

        return ResponseEntity.ok(
                new ApiResponse<>(true, "OK", "성공", response)
        );
    }
}