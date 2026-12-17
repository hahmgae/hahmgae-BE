package com.hamgae.recommendation.service;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.recommendation.entity.WalkType;
import com.hamgae.recommendation.repository.WalkTypeRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalkTypeService {

    private final WalkTypeRepository walkTypeRepository;

    // 산책 유형 카드 목록
    public List<WalkType> getWalkTypes() {
        return walkTypeRepository.findAllByOrderBySortOrderAsc();
    }

    // 선택 가능한 산책 유형 조회 (산책 시작·추천에서 사용)
    // 없으면 NOT_FOUND, 지원하지 않는 유형이면 UNPROCESSABLE
    public WalkType getAvailableWalkType(Long walkTypeId) {
        WalkType walkType = walkTypeRepository.findById(walkTypeId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.NOT_FOUND));

        if (!walkType.isAvailable()) {
            throw new CustomException(ErrorCode.UNPROCESSABLE);
        }

        return walkType;
    }
}
