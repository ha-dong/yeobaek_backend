package com.app.yeoback_backend.aop.aspect.handler;


import com.app.yeoback_backend.aop.aspect.util.MethodMatcher;
import lombok.RequiredArgsConstructor;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;

//  Advice(매니저가 계약서 작성)
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class SimpleHandler implements InvocationHandler {
    private final Object target;
    private final MethodMatcher methodMatcher;

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
//        invoke: 타겟 메소드를 실행해주는 메소드
        Object returnValue = method.invoke(target, args);

//        주변 로직을 알맞은 시점에 실행해 준다.
        if(returnValue instanceof String && methodMatcher.matches(method)){
            return ((String) returnValue) + "!!!";
        }
        return returnValue;
    }
}


















