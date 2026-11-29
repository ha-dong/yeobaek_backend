package com.app.yeoback_backend.dto.auth;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 인증코드 발송 결과. 시간은 epoch milliseconds.
 * testCode 는 verification.expose-code=true(개발용)일 때만 채워진다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL) /* 해석: JSON 포함 규칙, 기능: NON_NULL = 값이 null 인 칸은 JSON 에서 뺌 */
public record SentCodeDTO(long expiresAt, long resendAvailableAt, String testCode) {
}
