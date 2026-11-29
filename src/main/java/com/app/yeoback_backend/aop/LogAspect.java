package com.app.yeoback_backend.aop;


import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.Arrays;
import java.util.stream.Collectors;

@Aspect /* 해석: 관점(공통 기능), 기능: 여러 메서드에 끼어드는 AOP 규칙 클래스라고 표시 */
@Configuration /* 해석: 설정 클래스, 기능: Bean 으로 등록되고, 안의 @Bean 메서드로 다른 Bean 을 만듦 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class LogAspect {
    @Around("logStatusAnnotated()") /* 해석: 감싸기 조언, 기능: 대상 메서드 실행 전·후를 감쌈 (proceed() 를 불러야 진짜 메서드가 실행) */
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable{
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String args = Arrays.stream(joinPoint.getArgs()).map(String::valueOf).collect(Collectors.joining(", "));
        log.info("▶ [{}#{}] 호출 args=({})", className, methodName, args);
        Object result = joinPoint.proceed();
        log.info("◀ [{}#{}] 완료", className, methodName);
        return result;
    }

    @AfterReturning(value = "logStatusWithReturnAnnotated()", returning = "returnValue") /* 해석: 정상 종료 후 조언, 기능: 대상 메서드가 값을 돌려준 뒤 실행 (returning = 돌려준 값) */
    public void afterReturning(JoinPoint joinPoint, Object returnValue) throws IOException {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String args = Arrays.stream(joinPoint.getArgs()).map(String::valueOf).collect(Collectors.joining(", "));
        log.info("▶ [{}#{}] 호출 args=({})", className, methodName, args);
        log.info("◀ [{}#{}] Return: {}", className, methodName, returnValue);
    }

    @Pointcut("@annotation(com.app.yeoback_backend.aop.annotation.LogStatus)") /* 해석: 끼어들 지점, 기능: 어떤 메서드에 끼어들지 조건을 정하고 이름(아래 메서드명)을 붙임 */
    public void logStatusAnnotated(){}

    @Pointcut("@annotation(com.app.yeoback_backend.aop.annotation.LogStatusWithReturn)") /* 해석: 끼어들 지점, 기능: 어떤 메서드에 끼어들지 조건을 정하고 이름(아래 메서드명)을 붙임 */
    public void logStatusWithReturnAnnotated(){}
}

















