package com.hamgae.dog.service;

import com.hamgae.dog.dto.DogSummary;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DogService {

    private final DogRepository dogRepository;

    /**
     * 해당 회원이 소유한 반려견인지 확인하고 요약 정보를 반환합니다.
     * 반려견이 없거나 다른 회원의 반려견이면 NOT_FOUND (존재 여부를 노출하지 않기 위해 FORBIDDEN 대신 사용)
     */
    public DogSummary getOwnedDog(Long memberId, Long dogId) {
        return dogRepository.findByIdAndMemberId(dogId, memberId)
                .map(DogSummary::from)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));
    }
}
