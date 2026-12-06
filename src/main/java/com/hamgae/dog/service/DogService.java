package com.hamgae.dog.service;

import com.hamgae.dog.dto.DogResponse;
import com.hamgae.dog.dto.DogSummary;
import com.hamgae.dog.dto.DogUpdateRequest;
import com.hamgae.dog.entity.Dog;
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

    /**
     * 로그인한 회원의 반려견 이름·크기를 수정합니다. (변경 감지로 저장)
     * 클래스가 readOnly라 수정 메서드에는 @Transactional을 따로 붙여야 DB에 반영됩니다.
     */
    @Transactional
    public DogResponse updateMyDog(Long memberId, DogUpdateRequest request) {
        Dog dog = dogRepository.findByMemberId(memberId)
                .orElseThrow(() -> new CustomException(ErrorCode.NOT_FOUND));

        dog.update(request.name(), request.size());
        return DogResponse.from(dog);
    }
}
