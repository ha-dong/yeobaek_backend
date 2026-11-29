package com.app.yeoback_backend.common.enumeration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum OAuthProvider {
    KAKAO("kakao"), NAVER("naver"), GOOGLE("google");

    private final String value;

    private static final Map<String, OAuthProvider> OAUTH_PROVIDER_MAP =
            Arrays.stream(OAuthProvider.values()).collect(Collectors.toMap(OAuthProvider::getValue, Function.identity()));

    @JsonCreator /* 해석: JSON 생성자, 기능: JSON 값을 받을 때 이 생성자로 객체를 만듦 */
    OAuthProvider(String value) {
        this.value = value;
    }

    @JsonValue /* 해석: JSON 값, 기능: 이 객체를 JSON 으로 보낼 때 이 메서드가 돌려준 값으로 보냄 */
    public String getValue() {
        return value;
    }

    public static OAuthProvider getOAuthProvider(String value) {
        return OAUTH_PROVIDER_MAP.get(value);
    }
}
