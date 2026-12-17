package com.hamgae.global.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * CORS 허용 Origin 목록.
 * application.yaml 의 cors.allowed-origins 또는 환경변수 CORS_ALLOWED_ORIGINS(쉼표 구분)로 설정한다.
 */
@ConfigurationProperties(prefix = "cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
