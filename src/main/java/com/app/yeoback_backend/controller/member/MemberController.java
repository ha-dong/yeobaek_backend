package com.app.yeoback_backend.controller.member;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 화면은 React(yeoback_front)가 그린다.
 * 이 컨트롤러는 서버 쪽에서 "/member/**" 로 보내는 요청(OAuth 성공/실패, 인증 실패 등)을
 * 같은 경로의 React 화면으로 넘겨주는 역할만 한다.
 *   /member/join  → React 회원가입 화면 (쿼리스트링·해시 그대로 전달)
 *   /member/login → React 로그인 화면
 */
@Controller /* 해석: 컨트롤러(페이지 안내 데스크), 기능: 주소 요청을 받아 페이지 이동(redirect) 등으로 답함 */
@RequestMapping("/member") /* 해석: 요청 주소 연결, 기능: 이 클래스의 모든 주소 앞에 공통으로 붙는 주소 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class MemberController {

    // application.yaml 의 app.front-url (기본값: Vite 개발 서버)
    @Value("${app.front-url:http://localhost:5173}") /* 해석: 설정 값 주입, 기능: application 설정의 ${이름} 값을 넣음 (: 뒤는 기본값) */
    private String frontUrl;

    // 회원가입 페이지 이동
    @GetMapping("/join") /* 해석: GET 주소 연결, 기능: GET(보기) 요청이 이 주소로 오면 이 메서드 실행 */
    public RedirectView goToJoinPage(HttpServletRequest request) {
        return toFront("/member/join", request.getQueryString(), null);
    }

    // 로그인 페이지 이동
    @GetMapping("/login") /* 해석: GET 주소 연결, 기능: GET(보기) 요청이 이 주소로 오면 이 메서드 실행 */
    public RedirectView login(@CookieValue(value = "remember", required = false) /* 해석: 쿠키 값, 기능: 브라우저 쿠키 값을 꺼내 이 매개변수에 넣음 */ boolean remember,
                              @CookieValue(value = "rememberEmail", required = false) /* 해석: 쿠키 값, 기능: 브라우저 쿠키 값을 꺼내 이 매개변수에 넣음 */ String rememberEmail,
                              HttpServletRequest request) {
        // 쿠키는 백엔드 도메인에 있어서 React가 직접 못 읽으므로 쿼리로 넘긴다
        String email = remember ? rememberEmail : null;
        return toFront("/member/login", request.getQueryString(), email);
    }

    private RedirectView toFront(String path, String queryString, String rememberEmail) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(frontUrl).path(path).query(queryString);
        if (rememberEmail != null && !rememberEmail.isBlank()) {
            builder.queryParam("rememberEmail", rememberEmail);
        }
        String target = builder.build().encode().toUriString();
        log.info("redirect to front: {}", target);
        return new RedirectView(target);
    }
}
