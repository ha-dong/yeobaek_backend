package com.app.yeoback_backend.controller.member;

import com.app.yeoback_backend.aop.annotation.LogStatus;
import com.app.yeoback_backend.auth.JwtTokenProvider;
import com.app.yeoback_backend.dto.MemberDTO;
import com.app.yeoback_backend.service.MemberService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController /* 해석: REST 컨트롤러(안내 데스크), 기능: @Controller+@ResponseBody → 메서드가 돌려준 값을 JSON 으로 화면에 보냄 */
@RequestMapping("/api/member") /* 해석: 요청 주소 연결, 기능: 이 클래스의 모든 주소 앞에 공통으로 붙는 주소 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class MemberAPIController {
    private final MemberService memberService;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final HttpServletResponse response;

    // 회원가입
    @PostMapping("/join") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    @LogStatus /* 해석: 로그 상태(팀이 만든 이름표), 기능: LogAspect 가 실행 전 ▶ · 후 ◀ 를 서버 로그에 남김 */
    public ResponseEntity<?> join(@RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ MemberDTO memberDTO) {
        log.info("memberDTO {}", memberDTO);
        memberService.join(memberDTO);

        return ResponseEntity.ok(Map.of("message", "회원가입 성공"));
    }
}