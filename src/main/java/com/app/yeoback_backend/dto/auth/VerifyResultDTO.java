package com.app.yeoback_backend.dto.auth;

import com.fasterxml.jackson.annotation.JsonInclude;

/** 인증코드 확인 결과. reason: mismatch · expired · too_many · no_code */
@JsonInclude(JsonInclude.Include.NON_NULL) /* 해석: JSON 포함 규칙, 기능: NON_NULL = 값이 null 인 칸은 JSON 에서 뺌 */
public record VerifyResultDTO(boolean ok, String reason, Integer attemptsLeft) {
    public static VerifyResultDTO success() {
        return new VerifyResultDTO(true, null, null);
    }

    public static VerifyResultDTO fail(String reason) {
        return new VerifyResultDTO(false, reason, null);
    }

    public static VerifyResultDTO mismatch(int attemptsLeft) {
        return new VerifyResultDTO(false, "mismatch", attemptsLeft);
    }
}
