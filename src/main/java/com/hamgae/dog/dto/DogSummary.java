package com.hamgae.dog.dto;

import com.hamgae.dog.entity.Dog;

/**
 * 다른 도메인(산책 등)에 반려견 정보를 넘길 때 사용하는 요약 DTO
 */
public record DogSummary(
        Long dogId,
        String name
) {
    public static DogSummary from(Dog dog) {
        return new DogSummary(dog.getId(), dog.getName());
    }
}
