package com.hamgae.dog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.hamgae.dog.dto.DogResponse;
import com.hamgae.dog.dto.DogSummary;
import com.hamgae.dog.dto.DogUpdateRequest;
import com.hamgae.dog.entity.Dog;
import com.hamgae.dog.entity.DogSize;
import com.hamgae.dog.repository.DogRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DogServiceTest {

    @Mock
    private DogRepository dogRepository;

    @InjectMocks
    private DogService dogService;

    @Test
    void 본인_반려견이면_요약_정보를_반환한다() {
        Dog dog = Dog.create(1L, "콩이", DogSize.SMALL);
        ReflectionTestUtils.setField(dog, "id", 10L);
        given(dogRepository.findByIdAndMemberId(10L, 1L)).willReturn(Optional.of(dog));

        DogSummary result = dogService.getOwnedDog(1L, 10L);

        assertThat(result).isEqualTo(new DogSummary(10L, "콩이"));
    }

    @Test
    void 반려견이_없으면_NOT_FOUND() {
        given(dogRepository.findByIdAndMemberId(99L, 1L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> dogService.getOwnedDog(1L, 99L))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void 다른_회원의_반려견이면_NOT_FOUND() {
        // 반려견 10은 회원 2의 것이라 (10, 1) 조합으로는 조회되지 않음
        given(dogRepository.findByIdAndMemberId(10L, 1L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> dogService.getOwnedDog(1L, 10L))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void 반려견_이름과_크기를_수정한다() {
        Dog dog = Dog.create(1L, "콩이", DogSize.SMALL);
        ReflectionTestUtils.setField(dog, "id", 10L);
        given(dogRepository.findByMemberId(1L)).willReturn(Optional.of(dog));

        DogResponse result = dogService.updateMyDog(1L, new DogUpdateRequest("보리", DogSize.MEDIUM));

        assertThat(result).isEqualTo(new DogResponse(10L, "보리", DogSize.MEDIUM));
        assertThat(dog.getName()).isEqualTo("보리");
    }

    @Test
    void 수정할_반려견이_없으면_NOT_FOUND() {
        given(dogRepository.findByMemberId(1L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> dogService.updateMyDog(1L, new DogUpdateRequest("보리", DogSize.MEDIUM)))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }
}
