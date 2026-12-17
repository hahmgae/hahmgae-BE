package com.hamgae.community.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;

class FeedCursorTest {

    @Test
    void 인코딩한_커서를_다시_풀면_같은_값이다() {
        FeedCursor cursor = new FeedCursor(1_765_000_000_000L, 42L);

        assertThat(FeedCursor.decode(cursor.encode())).isEqualTo(cursor);
    }

    @Test
    void 형식이_잘못된_커서는_INVALID_REQUEST() {
        assertThatThrownBy(() -> FeedCursor.decode("not-a-cursor!!"))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }
}
