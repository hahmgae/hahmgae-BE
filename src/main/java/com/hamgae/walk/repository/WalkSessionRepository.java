package com.hamgae.walk.repository;

import com.hamgae.member.entity.Member;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface WalkSessionRepository
        extends JpaRepository<WalkSession, Long> {

    Optional<WalkSession> findByIdAndMemberId(
            Long id,
            Long memberId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Member m WHERE m.id = :memberId")
    Optional<Member> lockMemberForStart(@Param("memberId") Long memberId);

    boolean existsByMemberIdAndStatusIn(
            Long memberId,
            Collection<WalkStatus> statuses
    );

    Optional<WalkSession> findFirstByMemberIdAndStatusInOrderByIdDesc(
            Long memberId,
            Collection<WalkStatus> statuses
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT w FROM WalkSession w
            WHERE w.id = :id
            AND w.memberId = :memberId
            """)
    Optional<WalkSession> findForUpdate(
            @Param("id") Long id,
            @Param("memberId") Long memberId
    );
}