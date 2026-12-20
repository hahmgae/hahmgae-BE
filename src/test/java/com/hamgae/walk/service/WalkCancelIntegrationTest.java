package com.hamgae.walk.service;

import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.member.entity.Member;
import com.hamgae.member.service.WalkStatsService;
import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.entity.WalkSession;
import com.hamgae.walk.entity.WalkStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class WalkCancelIntegrationTest {

    @Autowired private EntityManager em;
    @Autowired private WalkEndService end;
    @Autowired private WalkStatsService stats;

    @ParameterizedTest
    @EnumSource(value = WalkStatus.class, names = {"RUNNING", "PAUSED", "END_CONFIRM", "COMPLETED"})
    void cancelAndRetry(WalkStatus status) {
        var member = Member.create(UUID.randomUUID().toString(), "test", "회원");
        em.persist(member);
        var id = member.getId();
        var dog = Dog.create(id, "강아지", DogSize.SMALL);
        em.persist(dog);
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        var walk = WalkSession.start(id, dog.getId(), "강아지", WalkMode.GENERAL, null, null, start);
        walk.updateDistance(BigDecimal.TEN);
        if (status == WalkStatus.PAUSED) {
            walk.pause(start.plusSeconds(5));
        }
        if (status == WalkStatus.END_CONFIRM || status == WalkStatus.COMPLETED) {
            walk.openEndConfirm(start.plusSeconds(5));
        }
        if (status == WalkStatus.COMPLETED) {
            walk.complete(start.plusSeconds(7));
            em.persist(walk);
            assertThat(stats.getWalkStats(id).totalWalks()).isOne();
        } else {
            em.persist(walk);
        }

        var result = end.cancel(id, walk.getId());
        em.flush();
        em.clear();
        assertThat(result.status()).isEqualTo(WalkStatus.CANCELED);
        assertThat(end.cancel(id, walk.getId())).isEqualTo(result);
        var stored = em.find(WalkSession.class, walk.getId());
        assertThat(stored.getRunningSinceAt()).isNull();
        assertThat(stored.getStatusBeforeConfirm()).isNull();
        assertThat(stored.getEndedAt()).isNotNull();
        if (status == WalkStatus.COMPLETED) {
            assertThat(stored.getEndedAt()).isEqualTo(start.plusSeconds(7));
        }
        if (status != WalkStatus.RUNNING) {
            assertThat(result.activeDurationMs()).isEqualTo(5000);
        }
        var totals = stats.getWalkStats(id);
        assertThat(totals.totalWalks()).isZero();
        assertThat(totals.totalDurationS()).isZero();
        assertThat(totals.totalDistanceM()).isZero();
    }

    @Test
    void runningTimeStopsAtCancellation() {
        Instant start = Instant.now();
        var walk = WalkSession.start(1L, 1L, "강아지", WalkMode.GENERAL, null, null, start);
        walk.cancel(start.plusSeconds(3));
        assertThat(walk.activeDurationAt(start.plusSeconds(10))).isEqualTo(3000);
    }
}
