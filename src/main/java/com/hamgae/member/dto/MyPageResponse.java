package com.hamgae.member.dto;

import com.hamgae.dog.dto.DogResponse;

public record MyPageResponse(
        String name,
        DogResponse dog
) {
}
