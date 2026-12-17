package com.hamgae.course.service;

// 도보 길찾기 API 연동 전까지 직선거리로 예상 시간을 계산한다.
final class WalkingTimeEstimator {

    private static final double WALKING_SPEED_MPS = 1.2;

    private WalkingTimeEstimator() {}

    static int seconds(double straightDistanceM) {
        return (int) Math.ceil(straightDistanceM / WALKING_SPEED_MPS);
    }
}
