package com.hamgae.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.hamgae.dog.dto.DogResponse;
import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import com.hamgae.member.dto.MyPageResponse;
import com.hamgae.member.entity.Member;
import com.hamgae.member.repository.MemberRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private DogRepository dogRepository;

    @InjectMocks
    private MemberService memberService;

    @Test
    void 회원_이름과_반려견_정보를_반환한다() {
        Member member = Member.create("hamgae", "hashed", "김함개");
        Dog dog = Dog.create(1L, "콩이", DogSize.SMALL);
        ReflectionTestUtils.setField(dog, "id", 10L);
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));
        given(dogRepository.findByMemberId(1L)).willReturn(Optional.of(dog));

        MyPageResponse result = memberService.getMyPage(1L);

        assertThat(result).isEqualTo(
                new MyPageResponse("김함개", new DogResponse(10L, "콩이", DogSize.SMALL)));
    }

    @Test
    void 회원이_없으면_NOT_FOUND() {
        given(memberRepository.findById(1L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> memberService.getMyPage(1L))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }
}
