package com.app.yeoback_backend.common.enumeration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// 자유게시판 글 분류 (DB: post_category) : 잡담 / 장소 추천
public enum PostCategory {
    TALK("talk"), PLACE("place");

    private final String value;

    private static final Map<String, PostCategory> POST_CATEGORY_MAP =
            Arrays.stream(PostCategory.values()).collect(Collectors.toMap(PostCategory::getValue, Function.identity()));

    PostCategory(String value) { this.value = value; }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static PostCategory getPostCategory(String value) {
        return POST_CATEGORY_MAP.get(value);
    }
}
