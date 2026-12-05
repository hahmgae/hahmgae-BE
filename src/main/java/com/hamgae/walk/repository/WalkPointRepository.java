package com.hamgae.walk.repository;

import com.hamgae.walk.entity.WalkPoint;
import com.hamgae.walk.entity.WalkPointId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WalkPointRepository
        extends JpaRepository<WalkPoint, WalkPointId> {

    List<WalkPoint> findAllById_WalkSessionIdOrderById_SeqAsc(
            Long walkSessionId
    );

    Optional<WalkPoint> findFirstById_WalkSessionIdOrderById_SeqDesc(
            Long walkSessionId
    );
}