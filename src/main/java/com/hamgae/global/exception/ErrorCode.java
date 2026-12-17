package com.hamgae.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 정보를 찾을 수 없습니다."),
    CONFLICT(HttpStatus.CONFLICT, "요청이 현재 상태와 충돌합니다."),

    // 회원가입·로그인
    DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "이미 사용 중인 아이디예요."),
    PASSWORD_CONFIRM_MISMATCH(HttpStatus.BAD_REQUEST, "비밀번호가 일치하지 않아요."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않아요."),

    // 코스 별점
    RATING_COURSE_MISMATCH(HttpStatus.BAD_REQUEST, "산책한 코스와 평가하려는 코스가 달라요."),

    COURSE_START_POINT_TOO_FAR(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "코스 시작점에서 20m 이내로 이동해 주세요."
    ),
    COURSE_START_POINT_NOT_FOUND(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "코스에 시작점 좌표가 존재하지 않습니다."
    ),
    UNPROCESSABLE(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "요청을 처리할 수 없습니다."
    ),
    INTERNAL_SERVER_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "서버 내부 오류가 발생했습니다."
    );

    private final HttpStatus status;
    private final String message;
}