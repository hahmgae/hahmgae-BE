package com.hamgae.walk.dto;

import com.hamgae.walk.entity.WalkMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

public record WalkStartRequest(

        @NotNull
        @JsonDeserialize(using = IdDeserializer.class)
        Long dogId,

        @NotNull
        WalkMode mode,

        @JsonDeserialize(using = IdDeserializer.class)
        Long walkTypeId,

        @JsonDeserialize(using = IdDeserializer.class)
        Long followedCourseId,

        String recommendationId,

        @Valid
        Position position

) {
    // 소수 ID가 정수로 잘리거나 빈 문자열이 null이 되는 것을 막고 기존 숫자 문자열은 허용한다.
    static class IdDeserializer extends ValueDeserializer<Long> {
        @Override
        public Long deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
                return parser.getLongValue();
            }
            if (parser.hasToken(JsonToken.VALUE_STRING)) {
                try {
                    return Long.valueOf(parser.getString());
                } catch (NumberFormatException e) {
                    return context.reportInputMismatch(Long.class, "잘못된 ID 형식입니다.");
                }
            }
            return context.reportInputMismatch(Long.class, "ID는 정수여야 합니다.");
        }
    }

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