package com.hamgae.walk.dto;

import com.hamgae.walk.entity.WalkMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record WalkStartRequest(

        @NotBlank
        String dogId,

        @NotNull
        WalkMode mode,

        String walkTypeId,

        String followedCourseId,

        String recommendationId,

        @Valid
        Position position

) {
    public record Position(

            @NotNull
            @DecimalMin("-90.0")
            @DecimalMax("90.0")
            Double latitude,

            @NotNull
            @DecimalMin("-180.0")
            @DecimalMax("180.0")
            Double longitude

    ) {}
}