package com.hamgae.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.hamgae.auth.dto.LoginRequest;
import com.hamgae.auth.dto.SignupRequest;
import com.hamgae.auth.dto.TokenResponse;
import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.global.jwt.JwtProvider;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private DogRepository dogRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtProvider jwtProvider;

    @InjectMocks
    private AuthService authService;

    private static SignupRequest signupRequest(String password, String passwordConfirm) {
        return new SignupRequest("hamgae", password, passwordConfirm, "김함개", "콩이", DogSize.SMALL);
    }

    private static Member memberWithId(Long id) {
        Member member = Member.create("hamgae", "hashed", "김함개");
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }

    @Nested
    class 회원가입 {

        @Test
        void 회원과_반려견을_저장하고_토큰을_발급한다() {
            given(memberRepository.existsByLoginId("hamgae")).willReturn(false);
            given(passwordEncoder.encode("pw1234")).willReturn("hashed");
            given(memberRepository.save(any(Member.class))).willReturn(memberWithId(1L));
            given(jwtProvider.createAccessToken(1L)).willReturn("token");
            given(jwtProvider.getAccessTokenExpirationMs()).willReturn(86_400_000L);

            TokenResponse response = authService.signup(signupRequest("pw1234", "pw1234"));

            assertThat(response).isEqualTo(new TokenResponse("token", 86_400));

            ArgumentCaptor<Dog> dogCaptor = ArgumentCaptor.forClass(Dog.class);
            verify(dogRepository).save(dogCaptor.capture());
            assertThat(dogCaptor.getValue().getMemberId()).isEqualTo(1L);
            assertThat(dogCaptor.getValue().getName()).isEqualTo("콩이");
            assertThat(dogCaptor.getValue().getSize()).isEqualTo(DogSize.SMALL);
        }

        @Test
        void 비밀번호_확인이_다르면_PASSWORD_CONFIRM_MISMATCH() {
            assertThatThrownBy(() -> authService.signup(signupRequest("pw1234", "different")))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PASSWORD_CONFIRM_MISMATCH);

            verify(memberRepository, never()).save(any());
        }

        @Test
        void 아이디가_중복이면_DUPLICATE_LOGIN_ID() {
            given(memberRepository.existsByLoginId("hamgae")).willReturn(true);

            assertThatThrownBy(() -> authService.signup(signupRequest("pw1234", "pw1234")))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.DUPLICATE_LOGIN_ID);

            verify(memberRepository, never()).save(any());
        }
    }

    @Nested
    class 로그인 {

        @Test
        void 아이디와_비밀번호가_맞으면_토큰을_발급한다() {
            given(memberRepository.findByLoginId("hamgae")).willReturn(Optional.of(memberWithId(1L)));
            given(passwordEncoder.matches("pw1234", "hashed")).willReturn(true);
            given(jwtProvider.createAccessToken(1L)).willReturn("token");
            given(jwtProvider.getAccessTokenExpirationMs()).willReturn(86_400_000L);

            TokenResponse response = authService.login(new LoginRequest("hamgae", "pw1234"));

            assertThat(response.accessToken()).isEqualTo("token");
        }

        @Test
        void 아이디가_없으면_LOGIN_FAILED() {
            given(memberRepository.findByLoginId("nobody")).willReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(new LoginRequest("nobody", "pw1234")))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.LOGIN_FAILED);
        }

        @Test
        void 비밀번호가_틀리면_LOGIN_FAILED() {
            given(memberRepository.findByLoginId("hamgae")).willReturn(Optional.of(memberWithId(1L)));
            given(passwordEncoder.matches("wrong", "hashed")).willReturn(false);

            assertThatThrownBy(() -> authService.login(new LoginRequest("hamgae", "wrong")))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.LOGIN_FAILED);
        }
    }
}
