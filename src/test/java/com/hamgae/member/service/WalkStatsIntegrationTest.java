package com.hamgae.member.service;

import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.member.entity.Member;
import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.entity.WalkSession;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class WalkStatsIntegrationTest {

    @Autowired private EntityManager entityManager;
    @Autowired private WalkStatsService stats;
    private Long memberId;
    private Long dogId;

    @BeforeEach
    void setup() {
        var member = Member.create(UUID.randomUUID().toString(), "test", "회원");
        entityManager.persist(member);
        memberId = member.getId();
        var dog = Dog.create(memberId, "강아지", DogSize.SMALL);
        entityManager.persist(dog);
        dogId = dog.getId();
    }

    private void completed(String distance, long seconds) {
        Instant now = Instant.now();
        var walk = WalkSession.start(memberId, dogId, "강아지", WalkMode.GENERAL,
                null, null, now.minusSeconds(seconds));
        walk.updateDistance(new BigDecimal(distance));
        walk.openEndConfirm(now);
        walk.complete(now);
        entityManager.persist(walk);
    }

    private void assertStats(long count, String distance, long seconds) {
        var result = stats.getWalkStats(memberId);
        assertThat(result.totalWalks()).isEqualTo(count);
        assertThat(result.totalDistanceM()).isEqualByComparingTo(distance);
        assertThat(result.totalDurationS()).isEqualTo(seconds);
    }

    @Test
    void noWalks() {
        assertStats(0, "0", 0);
    }

    @Test
    void onlyZeroDistance() {
        completed("0", 90);
        assertStats(0, "0", 0);
    }

    @Test
    void mixedWalksCountOnlyPositiveDistances() {
        completed("0", 90);
        completed("100.25", 80);
        completed("0.01", 1);
        assertStats(2, "100.26", 81);
    }
}
