package com.hamgae.member.service;

import com.hamgae.dog.dto.DogResponse;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.member.dto.MyPageResponse;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;
    private final DogRepository dogRepository;

    public MyPageResponse getMyPage(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));
        DogResponse dog = dogRepository.findByMemberId(memberId)
                .map(DogResponse::from)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));

        return new MyPageResponse(member.getName(), dog);
    }
}
