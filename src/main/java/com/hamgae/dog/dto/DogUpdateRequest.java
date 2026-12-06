package com.hamgae.dog.dto;

import com.hamgae.dog.entity.DogSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 수정 화면은 기존 값이 채워진 상태라 두 값 모두 필수로 받습니다.
 */
public record DogUpdateRequest(
        @NotBlank(message = "반려견 이름을 입력해 주세요.")
        String name,

        @NotNull(message = "반려견 크기를 선택해 주세요.")
        DogSize size
) {
}
