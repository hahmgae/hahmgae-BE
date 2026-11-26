package com.hamgae.global.exception;

import com.hamgae.global.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(com.hamgae.global.exception.CustomException.class)
    public ResponseEntity<ApiResponse<Void>> handleCustomException(
            com.hamgae.global.exception.CustomException e
    ) {
        com.hamgae.global.exception.ErrorCode errorCode = e.getErrorCode();

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ApiResponse.fail(
                        errorCode.name(),
                        errorCode.getMessage()
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(
            MethodArgumentNotValidException e
    ) {
        com.hamgae.global.exception.ErrorCode errorCode = com.hamgae.global.exception.ErrorCode.INVALID_REQUEST;

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ApiResponse.fail(
                        errorCode.name(),
                        errorCode.getMessage()
                ));
    }
}