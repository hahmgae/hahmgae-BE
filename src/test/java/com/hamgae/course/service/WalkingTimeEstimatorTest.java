package com.hamgae.course.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class WalkingTimeEstimatorTest {

    @ParameterizedTest
    @CsvSource({"0,0", "0.1,1", "12,10", "12.01,11", "100,84"})
    @DisplayName("직선거리를 1.2m/s로 나누고 초 단위로 올림한다")
    void estimate(double distanceM, int seconds) {
        assertThat(WalkingTimeEstimator.seconds(distanceM)).isEqualTo(seconds);
    }
}
