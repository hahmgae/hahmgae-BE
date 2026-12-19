package com.hamgae.walk.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;

public record ActiveWalkResponse(
        Long dogId,
        @Schema(description = "필터링 전 마지막 저장 순번 + 1. 저장된 좌표가 없으면 0", minimum = "0")
        int nextSeq,
        @JsonUnwrapped WalkDetailResponse detail
) {}
