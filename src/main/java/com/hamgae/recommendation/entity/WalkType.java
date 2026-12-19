package com.hamgae.recommendation.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 멍지도 산책 유형 (킁킁길, 사뿐길, 든든길, 발자국길)
@Entity
@Table(
        name = "walk_types",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_walk_types_code",
                columnNames = "code"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WalkType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 유형 코드 (SNIFF, EASY, COMFORT, FOOTPRINT)
    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 200)
    private String description;

    // 카드에 표시할 예상 산책 시간(s)
    @Column(name = "expected_duration_s", nullable = false)
    private int expectedDurationS;

    // 카드에 표시할 예상 이동 거리(m)
    @Column(name = "expected_distance_m", nullable = false)
    private int expectedDistanceM;

    // false면 카드는 보이지만 선택 불가 (발자국길: 현재 지원하지 않는 기능)
    @Column(nullable = false)
    private boolean available;

    // 카드 표시 순서
    @Column(nullable = false)
    private int sortOrder;

    public static WalkType create(
            String code,
            String name,
            String description,
            int expectedDurationS,
            int expectedDistanceM,
            boolean available,
            int sortOrder
    ) {
        WalkType walkType = new WalkType();

        walkType.code = code;
        walkType.name = name;
        walkType.description = description;
        walkType.expectedDurationS = expectedDurationS;
        walkType.expectedDistanceM = expectedDistanceM;
        walkType.available = available;
        walkType.sortOrder = sortOrder;

        return walkType;
    }
}
