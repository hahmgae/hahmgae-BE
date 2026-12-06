package com.hamgae.auth.dto;

import com.hamgae.dog.entity.DogSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 명세상 아이디·비밀번호 형식 제한은 없지만, 아래 길이 제한은 기술적인 이유로 둡니다.
 * - 아이디·이름 100자: DB 컬럼 길이
 * - 비밀번호 72자: BCrypt가 72바이트까지만 처리
 */
public record SignupRequest(
        @NotBlank(message = "아이디를 입력해 주세요.")
        @Size(max = 100, message = "아이디는 100자 이하로 입력해 주세요.")
        String loginId,

        @NotBlank(message = "비밀번호를 입력해 주세요.")
        @Size(max = 72, message = "비밀번호는 72자 이하로 입력해 주세요.")
        String password,

        @NotBlank(message = "비밀번호 확인을 입력해 주세요.")
        String passwordConfirm,

        @NotBlank(message = "이름을 입력해 주세요.")
        @Size(max = 100, message = "이름은 100자 이하로 입력해 주세요.")
        String name,

        @NotBlank(message = "반려견 이름을 입력해 주세요.")
        String dogName,

        @NotNull(message = "반려견 크기를 선택해 주세요.")
        DogSize dogSize
) {
}
