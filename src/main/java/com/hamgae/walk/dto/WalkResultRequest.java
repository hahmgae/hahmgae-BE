package com.hamgae.walk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record WalkResultRequest(

        // 앞뒤 공백 제거 후 1~150자 (서비스에서 검증)
        @NotBlank
        String name,

        @NotNull
        Boolean sharePublicly

) {}
