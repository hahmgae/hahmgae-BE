package com.hamgae.community.service;

import com.hamgae.global.exception.CustomException;
import com.hamgae.global.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 목록 커서: (정렬 기준 값, 코스 id)를 "key:id" 형태로 만들어 Base64로 감싼 값
 * - 인기순: key = 좋아요 수
 * - 최신순: key = 공유 시각(epoch milli)
 * 프론트는 내용을 해석하지 않고 받은 그대로 다음 요청에 넘기면 됩니다.
 */
public record FeedCursor(long key, long id) {

    public String encode() {
        String raw = key + ":" + id;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static FeedCursor decode(String cursor) {
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split(":");
            if (parts.length != 2) {
                throw new CustomException(ErrorCode.INVALID_REQUEST);
            }
            return new FeedCursor(Long.parseLong(parts[0]), Long.parseLong(parts[1]));
        } catch (IllegalArgumentException e) {
            // Base64 형식 오류, 숫자 변환 오류
            throw new CustomException(ErrorCode.INVALID_REQUEST);
        }
    }
}
