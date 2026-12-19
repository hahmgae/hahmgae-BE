package com.hamgae.member.service;

import com.hamgae.member.dto.WalkStatsResponse;
import com.hamgae.member.repository.MemberWalkStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalkStatsService {

    private final MemberWalkStatsRepository memberWalkStatsRepository;

    /**
     * 완료된 산책의 총 횟수·거리·시간 (진행 중이거나 일시정지한 산책은 제외)
     */
    public WalkStatsResponse getWalkStats(Long memberId) {
        return WalkStatsResponse.from(memberWalkStatsRepository.sumCompleted(memberId));
    }
}
