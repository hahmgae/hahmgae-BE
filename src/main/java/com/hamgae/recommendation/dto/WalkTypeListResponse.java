package com.hamgae.recommendation.dto;

import com.hamgae.recommendation.entity.WalkType;

import java.util.List;

public record WalkTypeListResponse(

        List<Item> items

) {
    public record Item(
            String walkTypeId,
            String code,
            String name,
            String description,
            int expectedDurationS,
            int expectedDistanceM,
            boolean available
    ) {
        public static Item from(WalkType walkType) {
            return new Item(
                    walkType.getId().toString(),
                    walkType.getCode(),
                    walkType.getName(),
                    walkType.getDescription(),
                    walkType.getExpectedDurationS(),
                    walkType.getExpectedDistanceM(),
                    walkType.isAvailable()
            );
        }
    }

    public static WalkTypeListResponse from(List<WalkType> walkTypes) {
        return new WalkTypeListResponse(
                walkTypes.stream()
                        .map(Item::from)
                        .toList()
        );
    }
}
