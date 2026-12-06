package com.hamgae.auth.dto;

/**
 * @param accessToken 요청 헤더에 Authorization: Bearer {accessToken} 형식으로 사용
 * @param expiresIn   토큰 유효 시간(초)
 */
public record TokenResponse(
        String accessToken,
        long expiresIn
) {
}
