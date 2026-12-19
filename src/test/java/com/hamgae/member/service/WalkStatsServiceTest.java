package com.hamgae.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.hamgae.member.dto.WalkStatsResponse;
import com.hamgae.member.dto.WalkStatsRow;
import com.hamgae.member.repository.MemberWalkStatsRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WalkStatsServiceTest {

    private static final Long ME = 1L;

    @Mock
    private MemberWalkStatsRepository memberWalkStatsRepository;

    @InjectMocks
    private WalkStatsService walkStatsService;

    @Test
    void 완료된_산책의_횟수_거리_시간을_반환하고_시간은_초로_바꾼다() {
        given(memberWalkStatsRepository.sumCompleted(ME))
                .willReturn(new WalkStatsRow(22L, new BigDecimal("2140.50"), 40_320_999L));

        WalkStatsResponse result = walkStatsService.getWalkStats(ME);

        assertThat(result.totalWalks()).isEqualTo(22);
        assertThat(result.totalDistanceM()).isEqualByComparingTo("2140.50");
        assertThat(result.totalDurationS()).isEqualTo(40_320);
    }

    @Test
    void 산책_기록이_없으면_모두_0() {
        given(memberWalkStatsRepository.sumCompleted(ME))
                .willReturn(new WalkStatsRow(0L, null, null));

        WalkStatsResponse result = walkStatsService.getWalkStats(ME);

        assertThat(result.totalWalks()).isZero();
        assertThat(result.totalDistanceM()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.totalDurationS()).isZero();
    }
}
