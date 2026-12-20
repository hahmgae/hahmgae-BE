package com.hamgae.member.repository;

import com.hamgae.member.dto.WalkStatsRow;
import com.hamgae.walk.entity.WalkSession;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * 마이페이지 산책 기록 통계 조회 전용 (읽기만 함)
 * walk_sessions 쓰기·상태 관리는 산책 파트 WalkSessionRepository 담당
 */
public interface MemberWalkStatsRepository extends Repository<WalkSession, Long> {

    @Query("""
            select new com.hamgae.member.dto.WalkStatsRow(
                count(w), sum(w.distanceM), sum(w.activeDurationMs)
            )
            from WalkSession w
            where w.memberId = :memberId
              and w.status = com.hamgae.walk.entity.WalkStatus.COMPLETED
              and w.distanceM > 0
            """)
    WalkStatsRow sumCompleted(@Param("memberId") Long memberId);
}
