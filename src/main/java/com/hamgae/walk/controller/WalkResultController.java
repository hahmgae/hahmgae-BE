package com.hamgae.walk.controller;

import com.hamgae.global.response.ApiResponse;
import com.hamgae.walk.dto.WalkResultRequest;
import com.hamgae.walk.dto.WalkResultResponse;
import com.hamgae.walk.service.WalkResultService;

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
public class WalkResultController {

    private final WalkResultService walkResultService;

    @Value("${WALK_DEV_MEMBER_ID}")
    private Long memberId;

    @Operation(summary = "결과 이름 저장·공유")
    @PutMapping("/{walkId}/result")
    public ResponseEntity<ApiResponse<WalkResultResponse>> saveResult(
            @PathVariable("walkId") Long walkId,
            @Valid @RequestBody WalkResultRequest request
    ) {
        WalkResultResponse response =
                walkResultService.saveResult(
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
