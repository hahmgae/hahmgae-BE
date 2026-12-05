package com.hamgae.course.service;

import com.hamgae.course.repository.CourseRepository;
import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 다른 도메인(A 파트)에서 코스를 갱신할 때 쓰는 서비스
@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;

    // 좋아요 등록 시 호출 (A 파트 좋아요 트랜잭션 안에서)
    // 코스가 없으면 NOT_FOUND
    @Transactional
    public void increaseLikeCount(Long courseId) {
        if (courseRepository.increaseLikeCount(courseId) == 0) {
            throw new CustomException(ErrorCode.NOT_FOUND);
        }
    }

    // 좋아요 취소 시 호출
    // 이미 0이면 그대로 둠
    @Transactional
    public void decreaseLikeCount(Long courseId) {
        courseRepository.decreaseLikeCount(courseId);
    }
}
