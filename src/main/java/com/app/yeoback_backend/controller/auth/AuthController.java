package com.app.yeoback_backend.controller.auth;

import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.MemberDTO;
import com.app.yeoback_backend.dto.auth.CodeRequestDTO;
import com.app.yeoback_backend.dto.auth.LoginRequestDTO;
import com.app.yeoback_backend.dto.auth.LoginResponseDTO;
import com.app.yeoback_backend.dto.auth.PasswordResetRequestDTO;
import com.app.yeoback_backend.dto.auth.SentCodeDTO;
import com.app.yeoback_backend.dto.auth.VerifyResultDTO;
import com.app.yeoback_backend.service.AuthService;
import com.app.yeoback_backend.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 인증 API (/api/auth)
 *  POST /login            로그인 → { accessToken, member }
 *  POST /refresh          리프레시 토큰 쿠키 → { accessToken, member } (소셜 로그인 콜백 등)
 *  POST /logout           토큰 쿠키 삭제
 *  GET  /me               현재 로그인 회원 (Authorization: Bearer 필요)
 *  POST /code/send        인증코드 발송 (signup · reset)
 *  POST /code/verify      인증코드 확인
 *  POST /password/reset   비밀번호 재설정
 */
@RestController /* 해석: REST 컨트롤러(안내 데스크), 기능: @Controller+@ResponseBody → 메서드가 돌려준 값을 JSON 으로 화면에 보냄 */
@RequestMapping("/api/auth") /* 해석: 요청 주소 연결, 기능: 이 클래스의 모든 주소 앞에 공통으로 붙는 주소 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class AuthController {
    private final AuthService authService;
    private final MemberService memberService;

    @PostMapping("/login") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<LoginResponseDTO> login(@RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ LoginRequestDTO request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<LoginResponseDTO> refresh(HttpServletRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<Map<String, String>> logout() {
        authService.logout();
        return ResponseEntity.ok(Map.of("message", "로그아웃 되었어요."));
    }

    @GetMapping("/me") /* 해석: GET 주소 연결, 기능: GET(보기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<MemberDTO> me(@AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails user) {
        return ResponseEntity.ok(memberService.getMember(user.getLoginId()));
    }

    @PostMapping("/code/send") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<SentCodeDTO> sendCode(@RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ CodeRequestDTO request) {
        return ResponseEntity.ok(authService.sendCode(request));
    }

    @PostMapping("/code/verify") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<VerifyResultDTO> verifyCode(@RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ CodeRequestDTO request) {
        return ResponseEntity.ok(authService.verifyCode(request));
    }

    @PostMapping("/password/reset") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<Map<String, String>> resetPassword(@RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ PasswordResetRequestDTO request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", "비밀번호를 변경했어요."));
    }
}
