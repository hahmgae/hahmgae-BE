package com.hamgae.walk.service;

import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import com.hamgae.walk.dto.WalkStartRequest;
import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.repository.WalkSessionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class WalkStartConcurrencyTest {

    @Autowired private WalkService walks;
    @Autowired private WalkSessionRepository sessions;
    @Autowired private MemberRepository members;
    @Autowired private DogRepository dogs;

    @Test
    @DisplayName("같은 회원의 동시 시작 요청 중 하나만 성공한다")
    void simultaneousStarts() throws Exception {
        Long owner = members.save(Member.create(UUID.randomUUID().toString(), "test", "회원")).getId();
        Long dogId = dogs.save(Dog.create(owner, "강아지", DogSize.SMALL)).getId();
        var request = new WalkStartRequest(dogId, WalkMode.GENERAL, null, null, null, null);
        var barrier = new CyclicBarrier(2);
        Callable<Long> start = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            try {
                return walks.start(owner, request).walkId();
            } catch (CustomException ex) {
                assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
                return null;
            }
        };

        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(start);
            var second = pool.submit(start);
            var results = Arrays.asList(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            try {
                assertThat(results).containsOnlyOnce((Long) null);
                assertThat(results).filteredOn(Objects::nonNull).hasSize(1);
            } finally {
                results.stream().filter(Objects::nonNull).forEach(sessions::deleteById);
            }
        } finally {
            dogs.deleteById(dogId);
            members.deleteById(owner);
        }
    }
}
