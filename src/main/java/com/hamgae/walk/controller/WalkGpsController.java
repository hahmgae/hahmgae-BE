package com.hamgae.walk.controller;

import com.hamgae.global.response.ApiResponse;
import com.hamgae.walk.dto.WalkGpsRequest;
import com.hamgae.walk.dto.WalkGpsResponse;
import com.hamgae.walk.service.WalkGpsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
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
public class WalkGpsController {

    private final WalkGpsService walkGpsService;

    @Value("${WALK_DEV_MEMBER_ID}")
    private Long memberId;

    @Operation(summary = "GPS 경로 및 지표 갱신")
    @PostMapping("/{walkId}/points")
    public ResponseEntity<ApiResponse<WalkGpsResponse>> uploadPoints(
            @PathVariable("walkId") Long walkId,
            @Valid @RequestBody WalkGpsRequest request
    ) {

        WalkGpsResponse response =
                walkGpsService.uploadPoints(
                        memberId,
                        walkId,
                        request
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