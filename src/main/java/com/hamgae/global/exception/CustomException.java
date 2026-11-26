package com.hamgae.global.exception;

import lombok.Getter;

@Getter
public class CustomException extends RuntimeException {

    private final com.hamgae.global.exception.ErrorCode errorCode;

    public CustomException(com.hamgae.global.exception.ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}