package com.hamgae.dog.repository;

import com.hamgae.dog.entity.Dog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DogRepository extends JpaRepository<Dog, Long> {

    Optional<Dog> findByIdAndMemberId(Long id, Long memberId);

    Optional<Dog> findByMemberId(Long memberId);
}
