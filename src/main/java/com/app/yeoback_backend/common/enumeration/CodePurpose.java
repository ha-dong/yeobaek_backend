package com.app.yeoback_backend.common.enumeration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;

/** 인증코드 용도 (회원가입 · 비밀번호 재설정) */
public enum CodePurpose {
    SIGNUP("signup"), RESET("reset");

    private final String value;

    CodePurpose(String value) {
        this.value = value;
    }

    @JsonValue /* 해석: JSON 값, 기능: 이 객체를 JSON 으로 보낼 때 이 메서드가 돌려준 값으로 보냄 */
    public String getValue() {
        return value;
    }

    @JsonCreator /* 해석: JSON 생성자, 기능: JSON 값을 받을 때 이 생성자로 객체를 만듦 */
    public static CodePurpose from(String value) {
        return Arrays.stream(values()).filter(p -> p.value.equals(value)).findFirst().orElse(null);
    }
}
