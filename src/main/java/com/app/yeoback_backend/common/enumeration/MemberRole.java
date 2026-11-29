package com.app.yeoback_backend.common.enumeration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum MemberRole {
    ADMIN("admin"), MEMBER("member");

    private final String value;

    private static final Map<String, MemberRole> MEMBER_ROLE_MAP =
            Arrays.stream(MemberRole.values()).collect(Collectors.toMap(MemberRole::getValue, Function.identity()));

    @JsonCreator /* 해석: JSON 생성자, 기능: JSON 값을 받을 때 이 생성자로 객체를 만듦 */
    MemberRole(String value) {
        this.value = value;
    }

    @JsonValue /* 해석: JSON 값, 기능: 이 객체를 JSON 으로 보낼 때 이 메서드가 돌려준 값으로 보냄 */
    public String getValue() {
        return value;
    }

    public static MemberRole getMemberRole(String value) {
        return MEMBER_ROLE_MAP.get(value);
    }

    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + this.name()));
    }
}