package com.hamgae.recommendation.service;

import com.hamgae.recommendation.entity.WalkType;
import com.hamgae.recommendation.repository.WalkTypeRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 서버 시작 시 산책 유형이 비어 있으면 기본 4개를 넣음
// 문구는 피그마 기준, 예상 시간·거리는 임시값 (기획 확인 후 DB에서 수정 가능)
@Component
@RequiredArgsConstructor
public class WalkTypeSeeder implements ApplicationRunner {

    private final WalkTypeRepository walkTypeRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (walkTypeRepository.count() > 0) {
            return;
        }

        walkTypeRepository.saveAll(List.of(
                WalkType.create(
                        "SNIFF", "킁킁길",
                        "냄새 맡기 좋은 풀숲과 녹지가 많은 길이에요.",
                        30 * 60, 1800, true, 1
                ),
                WalkType.create(
                        "EASY", "사뿐길",
                        "평지가 많아 편하게 걷기 좋은 길이에요.",
                        20 * 60, 1300, true, 2
                ),
                WalkType.create(
                        "COMFORT", "든든길",
                        "산책에 필요한 편의시설이 잘 갖춰진 길이에요.",
                        40 * 60, 2400, true, 3
                ),
                WalkType.create(
                        "FOOTPRINT", "발자국길",
                        "이 시간대에 강아지들이 자주 걷는 길이에요.",
                        25 * 60, 1600, false, 4
                )
        ));
    }
}
