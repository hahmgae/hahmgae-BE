package com.hamgae.walk.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalkStartRequestTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    @DisplayName("산책 ID 입력은 Long 범위의 정수와 기존 숫자 문자열을 받고 선택값은 null을 유지한다")
    void readIds() {
        var request = mapper.readValue("""
                {"dogId":3000000000,"mode":"DOG_MAP","walkTypeId":"2","followedCourseId":null}
                """, WalkStartRequest.class);

        assertThat(request.dogId()).isEqualTo(3000000000L);
        assertThat(request.walkTypeId()).isEqualTo(2L);
        assertThat(request.followedCourseId()).isNull();
    }

    @Test
    @DisplayName("소수, 빈 문자열, Long 범위를 넘는 ID는 변환하지 않는다")
    void invalidIds() {
        for (String field : new String[]{"dogId", "walkTypeId", "followedCourseId"}) {
            for (String value : new String[]{"1.5", "\"\"", "9223372036854775808"}) {
                String json = "{\"" + field + "\":" + value + "}";
                assertThatThrownBy(() -> mapper.readValue(json, WalkStartRequest.class))
                        .isInstanceOf(JacksonException.class);
            }
        }
    }
}
