package com.hamgae.auth.controller;

import com.hamgae.auth.dto.LoginRequest;
import com.hamgae.auth.dto.SignupRequest;
import com.hamgae.auth.dto.TokenResponse;
import com.hamgae.auth.service.AuthService;
import com.hamgae.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "회원가입·로그인")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(
            summary = "회원가입",
            description = "회원과 반려견을 함께 등록하고 액세스 토큰을 발급합니다. "
                    + "아이디 중복 시 409 DUPLICATE_LOGIN_ID, 비밀번호 확인 불일치 시 400 PASSWORD_CONFIRM_MISMATCH"
    )
    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<TokenResponse>> signup(@RequestBody @Valid SignupRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(authService.signup(request)));
    }

    @Operation(
            summary = "로그인",
            description = "아이디·비밀번호가 맞으면 액세스 토큰을 발급합니다. 실패 시 401 LOGIN_FAILED"
    )
    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@RequestBody @Valid LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }
}
