package com.app.yeoback_backend.auth;

import com.app.yeoback_backend.service.OAuthLoginService;
import com.app.yeoback_backend.service.OAuthLoginService.OAuthLoginException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 소셜 로그인 성공(공급자 인증 완료) 후 처리
 *  - OAuthLoginService 로 회원을 찾거나 연동하거나 가입시킨다
 *  - 액세스/리프레시 토큰을 HttpOnly 쿠키로 내려주고 React 의 /oauth/callback 으로 보낸다
 *    (토큰을 URL 에 싣지 않는다. 콜백 화면이 POST /api/auth/refresh 로 토큰과 회원 정보를 받아 간다)
 *  - 진행할 수 없으면 React 로그인 화면으로 보내며 ?oauthError=<reason> 을 붙인다
 */
@Component /* 해석: 구성 요소(일반 직원), 기능: 이 클래스를 Bean 으로 등록 → 다른 곳에 주입됨 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class OAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {
    private final JwtTokenProvider jwtTokenProvider;
    private final OAuthLoginService oAuthLoginService;

    @Value("${app.front-url:http://localhost:5173}") /* 해석: 설정 값 주입, 기능: application 설정의 ${이름} 값을 넣음 (: 뒤는 기본값) */
    private String frontUrl;

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String provider = oAuth2User.getAttribute("provider");

        try {
            String loginId = oAuthLoginService.login(
                    provider,
                    attr(oAuth2User, "id"),
                    oAuth2User.getAttribute("email"),
                    oAuth2User.getAttribute("name"),
                    oAuth2User.getAttribute("profile"));

            jwtTokenProvider.createAccessToken(loginId, provider);
            jwtTokenProvider.createRefreshToken(loginId, provider);
            response.sendRedirect(frontUrl + "/oauth/callback");
        } catch (OAuthLoginException e) {
            log.warn("oauth login stopped ({}): {}", e.getReason(), e.getMessage());
            response.sendRedirect(frontUrl + "/member/login?oauthError=" + e.getReason());
        }
    }

    private String attr(OAuth2User user, String name) {
        Object value = user.getAttribute(name);
        return value == null ? null : value.toString();
    }
}
