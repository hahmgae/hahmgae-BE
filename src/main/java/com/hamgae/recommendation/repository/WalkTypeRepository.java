package com.hamgae.recommendation.repository;

import com.hamgae.recommendation.entity.WalkType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalkTypeRepository
        extends JpaRepository<WalkType, Long> {

    List<WalkType> findAllByOrderBySortOrderAsc();
}
