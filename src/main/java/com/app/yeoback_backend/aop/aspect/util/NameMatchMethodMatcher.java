package com.app.yeoback_backend.aop.aspect.util;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;

import java.lang.reflect.Method;

//    JoinPoint(광고, 영화, 예능 등)
@Primary /* 해석: 1순위, 기능: 같은 종류 Bean 이 여럿이면 이걸 먼저 주입 (이 클래스는 Bean 이 아니라 지금은 효과 없음) */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class NameMatchMethodMatcher implements MethodMatcher {
    private final String methodName;
    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public boolean matches(Method method) {
        return methodName.equals(method.getName());
    }
}
