package com.hamgae.dog.dto;

import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;

public record DogResponse(
        Long dogId,
        String name,
        DogSize size
) {
    public static DogResponse from(Dog dog) {
        return new DogResponse(dog.getId(), dog.getName(), dog.getSize());
    }
}
