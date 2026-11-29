package com.app.yeoback_backend.common.enumeration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum Status {
    ACTIVE("active"), SUSPENDED("suspended"), WITHDRAWN("withdrawn");

    private final String value;

    private  static final Map<String, Status> STATUS_MAP =
            Arrays.stream(Status.values()).collect(Collectors.toMap(Status::getValue, Function.identity()));;

    @JsonCreator /* 해석: JSON 생성자, 기능: JSON 값을 받을 때 이 생성자로 객체를 만듦 */
    Status(String value) { this.value = value; }

    @JsonValue /* 해석: JSON 값, 기능: 이 객체를 JSON 으로 보낼 때 이 메서드가 돌려준 값으로 보냄 */
    public String getValue() {
        return value;
    }

    public static Status getStatus(String value) {
        return STATUS_MAP.get(value);
    }
}
