package com.hamgae.walk.controller;

import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.jwt.JwtProvider;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import com.hamgae.walk.dto.WalkGpsRequest;
import com.hamgae.walk.dto.WalkStartRequest;
import com.hamgae.walk.entity.WalkMode;
import com.hamgae.walk.service.WalkEndService;
import com.hamgae.walk.service.WalkGpsService;
import com.hamgae.walk.service.WalkService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ActiveWalkControllerTest {

    private static final String PATH = "/api/v1/walks/active";

    @Autowired private MockMvc mvc;
    @Autowired private JwtProvider jwt;
    @Autowired private MemberRepository members;
    @Autowired private DogRepository dogs;
    @Autowired private WalkService walks;
    @Autowired private WalkEndService end;
    @Autowired private WalkGpsService gps;

    private Long owner;
    private Long dogId;

    @BeforeEach
    void setup() {
        owner = member();
        dogId = dogs.save(Dog.create(owner, "콩이", DogSize.SMALL)).getId();
    }

    private Long member() {
        return members.save(Member.create(UUID.randomUUID().toString(), "test", "회원")).getId();
    }

    private ResultActions active(Long memberId) throws Exception {
        return mvc.perform(get(PATH).header("Authorization", "Bearer " + jwt.createAccessToken(memberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("OK"));
    }

    private WalkStartRequest request() {
        return new WalkStartRequest(dogId, WalkMode.GENERAL, null, null, null, null);
    }

    @Test
    @DisplayName("인증이 필요하며 다른 회원의 세션이나 종료된 세션은 반환하지 않는다")
    void onlyOwnUnfinishedWalk() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        active(owner).andExpect(jsonPath("$.data").value(nullValue()));
        Long id = walks.start(owner, request()).walkId();
        active(member()).andExpect(jsonPath("$.data").value(nullValue()));
        end.openEndConfirm(owner, id);
        end.complete(owner, id);
        active(owner).andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    @DisplayName("반복 조회해도 일시정지와 종료 확인 상태 및 구간이 유지된다")
    void preserveState() throws Exception {
        Long id = walks.start(owner, request()).walkId();
        active(owner).andExpect(jsonPath("$.data.walkId").value(id))
                .andExpect(jsonPath("$.data.dogId").value(dogId))
                .andExpect(jsonPath("$.data.status").value("RUNNING"))
                .andExpect(jsonPath("$.data.mode").value("GENERAL"))
                .andExpect(jsonPath("$.data.nextSeq").value(0))
                .andExpect(jsonPath("$.data.points").isEmpty())
                .andExpect(jsonPath("$.data.detail").doesNotExist());
        var paused = walks.pause(owner, id);
        active(owner).andExpect(jsonPath("$.data.status").value("PAUSED"));
        end.openEndConfirm(owner, id);
        for (int i = 0; i < 2; i++) {
            active(owner).andExpect(jsonPath("$.data.status").value("END_CONFIRM"))
                    .andExpect(jsonPath("$.data.segmentNo").value(1))
                    .andExpect(jsonPath("$.data.activeDurationMs").value(paused.activeDurationMs()));
        }
        end.cancelEndConfirm(owner, id);
        active(owner).andExpect(jsonPath("$.data.status").value("PAUSED"));
        walks.resume(owner, id);
        active(owner).andExpect(jsonPath("$.data.segmentNo").value(2));
    }

    @Test
    @DisplayName("마지막 GPS가 경로에서 제외돼도 저장된 순번 다음부터 업로드한다")
    void continueAfterFilteredPoint() throws Exception {
        var start = walks.start(owner, request());
        var time = start.startedAt().minusSeconds(20);
        gps.uploadPoints(owner, start.walkId(), new WalkGpsRequest(List.of(
                new WalkGpsRequest.Point(0, 1, time, BigDecimal.ZERO, BigDecimal.ZERO, null),
                new WalkGpsRequest.Point(1, 1, time.plusSeconds(5), BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.valueOf(40)))));
        active(owner).andExpect(jsonPath("$.data.points.length()").value(1))
                .andExpect(jsonPath("$.data.nextSeq").value(2));
        var recovered = walks.getActiveWalk(owner);
        var next = new WalkGpsRequest.Point(recovered.nextSeq(), recovered.detail().segmentNo(),
                time.plusSeconds(10), new BigDecimal("0.0001"), BigDecimal.ZERO, null);
        gps.uploadPoints(owner, start.walkId(), new WalkGpsRequest(List.of(next)));
        active(owner).andExpect(jsonPath("$.data.nextSeq").value(3))
                .andExpect(jsonPath("$.data.points[1].seq").value(2))
                .andExpect(jsonPath("$.data.distanceM").value(11.12));
    }
}
