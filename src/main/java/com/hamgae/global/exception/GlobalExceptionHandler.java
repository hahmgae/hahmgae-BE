package com.hamgae.global.exception;

import com.hamgae.global.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // 비즈니스 예외
    @ExceptionHandler(CustomException.class)
    public ResponseEntity<ApiResponse<Void>> handleCustomException(CustomException e) {
        ErrorCode errorCode = e.getErrorCode();
        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ApiResponse.fail(errorCode.name(), errorCode.getMessage()));
    }

    // @Valid 검증 실패 → 첫 번째 필드 에러 메시지 반환
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        ErrorCode errorCode = ErrorCode.INVALID_REQUEST;
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse(errorCode.getMessage());

        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ApiResponse.fail(errorCode.name(), message));
    }

    // Spring MVC 표준 예외(404, 405, 잘못된 JSON 등) → ApiResponse 형식
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            @Nullable Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request
    ) {
        if (statusCode.is5xxServerError()) {
            log.error("Spring MVC 처리 중 서버 오류", ex);
        }

        String code = switch (statusCode.value()) {
            case 400 -> ErrorCode.INVALID_REQUEST.name();
            case 404 -> ErrorCode.NOT_FOUND.name();
            default -> {
                HttpStatus status = HttpStatus.resolve(statusCode.value());
                yield status != null ? status.name() : String.valueOf(statusCode.value());
            }
        };

        String message = switch (statusCode.value()) {
            case 400 -> ErrorCode.INVALID_REQUEST.getMessage();
            case 404 -> ErrorCode.NOT_FOUND.getMessage();
            case 405 -> "지원하지 않는 HTTP 메서드입니다.";
            case 415 -> "지원하지 않는 요청 형식입니다.";
            default -> "요청을 처리할 수 없습니다.";
        };

        return ResponseEntity
                .status(statusCode)
                .headers(headers)
                .body(ApiResponse.fail(code, message));
    }

    // 그 외 예상하지 못한 예외 → 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception e) {
        log.error("처리되지 않은 예외 발생", e);
        ErrorCode errorCode = ErrorCode.INTERNAL_SERVER_ERROR;
        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ApiResponse.fail(errorCode.name(), errorCode.getMessage()));
    }
}
