package com.hamgae.global.auth;

import io.swagger.v3.oas.annotations.Parameter;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 컨트롤러 파라미터에 붙이면 로그인한 회원의 ID(Long)가 주입됩니다.
 *
 * <pre>
 * public ApiResponse&lt;...&gt; startWalk(@LoginMember Long memberId) { ... }
 * </pre>
 *
 * Swagger 화면에는 파라미터로 노출되지 않습니다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Parameter(hidden = true)
public @interface LoginMember {
}
