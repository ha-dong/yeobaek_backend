package com.app.yeoback_backend.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 소셜 로그인 실패 (사용자가 동의를 취소, 공급자 오류 등)
 * 기본 동작은 백엔드의 /login?error 로 가는데 그런 화면이 없으므로 React 로그인 화면으로 보낸다.
 */
@Component /* 해석: 구성 요소(일반 직원), 기능: 이 클래스를 Bean 으로 등록 → 다른 곳에 주입됨 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class OAuth2FailureHandler implements AuthenticationFailureHandler {

    @Value("${app.front-url:http://localhost:5173}") /* 해석: 설정 값 주입, 기능: application 설정의 ${이름} 값을 넣음 (: 뒤는 기본값) */
    private String frontUrl;

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        log.warn("oauth login failed: {}", exception.getMessage());
        response.sendRedirect(frontUrl + "/member/login?oauthError=failed");
    }
}
