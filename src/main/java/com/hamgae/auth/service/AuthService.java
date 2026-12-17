package com.hamgae.auth.service;

import com.hamgae.auth.dto.LoginRequest;
import com.hamgae.auth.dto.SignupRequest;
import com.hamgae.auth.dto.TokenResponse;
import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.global.jwt.JwtProvider;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final MemberRepository memberRepository;
    private final DogRepository dogRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    /**
     * 회원과 반려견을 한 트랜잭션으로 생성하고 액세스 토큰을 발급합니다.
     * (반려견 없는 회원이 생기지 않도록)
     */
    @Transactional
    public TokenResponse signup(SignupRequest request) {
        if (!request.password().equals(request.passwordConfirm())) {
            throw new CustomException(ErrorCode.PASSWORD_CONFIRM_MISMATCH);
        }
        if (memberRepository.existsByLoginId(request.loginId())) {
            throw new CustomException(ErrorCode.DUPLICATE_LOGIN_ID);
        }

        Member member = saveMember(request);
        dogRepository.save(Dog.create(member.getId(), request.dogName(), request.dogSize()));

        return issueToken(member.getId());
    }

    /**
     * 아이디가 없거나 비밀번호가 틀리면 같은 401을 반환합니다. (어느 쪽이 틀렸는지 노출하지 않음)
     */
    public TokenResponse login(LoginRequest request) {
        Member member = memberRepository.findByLoginId(request.loginId())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new CustomException(ErrorCode.LOGIN_FAILED));

        return issueToken(member.getId());
    }

    private Member saveMember(SignupRequest request) {
        try {
            return memberRepository.save(Member.create(
                    request.loginId(),
                    passwordEncoder.encode(request.password()),
                    request.name()
            ));
        } catch (DataIntegrityViolationException e) {
            // 중복 확인 후 저장 사이에 같은 아이디가 먼저 가입된 경우 (UNIQUE 제약 위반)
            throw new CustomException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
    }

    private TokenResponse issueToken(Long memberId) {
        return new TokenResponse(
                jwtProvider.createAccessToken(memberId),
                jwtProvider.getAccessTokenExpirationMs() / 1000
        );
    }
}
