package com.hamgae.walk.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record WalkGpsRequest(

        @NotEmpty
        List<@NotNull @Valid Point> points

) {
    public record Point(

            @NotNull
            @Min(0)
            Integer seq,

            @NotNull
            @Min(1)
            Integer segmentNo,

            @NotNull
            Instant recordedAt,

            @NotNull
            @DecimalMin("-90.0")
            @DecimalMax("90.0")
            BigDecimal latitude,

            @NotNull
            @DecimalMin("-180.0")
            @DecimalMax("180.0")
            BigDecimal longitude,

            @DecimalMin("0.0")
            @DecimalMax("999999.99")
            BigDecimal accuracyM

    ) {}
}