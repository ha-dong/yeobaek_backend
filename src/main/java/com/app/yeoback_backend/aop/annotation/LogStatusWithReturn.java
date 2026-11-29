package com.app.yeoback_backend.aop.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD) /* 해석: 붙일 위치, 기능: 직접 만든 이름표를 어디(METHOD = 메서드)에 붙일 수 있는지 정함 */
@Retention(RetentionPolicy.RUNTIME) /* 해석: 유지 기간, 기능: RUNTIME = 서버 실행 중에도 이름표가 남아 Spring 이 읽을 수 있게 함 */
public @interface LogStatusWithReturn {}
