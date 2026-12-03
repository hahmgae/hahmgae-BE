package com.hamgae.global.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class JwtProviderTest {

    private static final String SECRET = "test-secret-key-must-be-at-least-32-bytes-long";
    private static final String OTHER_SECRET = "another-secret-key-must-be-at-least-32-bytes!!";

    private final JwtProvider jwtProvider = new JwtProvider(new JwtProperties(SECRET, 60_000));

    @Test
    void 발급한_토큰에서_memberId를_꺼낸다() {
        String token = jwtProvider.createAccessToken(1L);

        assertThat(jwtProvider.parseMemberId(token)).contains(1L);
    }

    @Test
    void 다른_키로_서명된_토큰은_거부한다() {
        JwtProvider otherProvider = new JwtProvider(new JwtProperties(OTHER_SECRET, 60_000));
        String token = otherProvider.createAccessToken(1L);

        assertThat(jwtProvider.parseMemberId(token)).isEmpty();
    }

    @Test
    void 만료된_토큰은_거부한다() {
        JwtProvider expiredProvider = new JwtProvider(new JwtProperties(SECRET, -1_000));
        String token = expiredProvider.createAccessToken(1L);

        assertThat(jwtProvider.parseMemberId(token)).isEmpty();
    }

    @Test
    void 형식이_잘못된_토큰은_거부한다() {
        assertThat(jwtProvider.parseMemberId("not-a-jwt")).isEmpty();
    }
}
