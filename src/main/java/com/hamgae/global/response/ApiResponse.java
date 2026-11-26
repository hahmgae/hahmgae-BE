package com.hamgae.global.response;

public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data
) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(
                true, "SUCCESS", "요청 성공", data
        );
    }

    public static <T> ApiResponse<T> fail(
            String code, String message
    ) {
        return new ApiResponse<>(
                false, code, message, null
        );
    }
}