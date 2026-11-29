package com.app.yeoback_backend.common.advice;

import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.MemberDTO;
import com.app.yeoback_backend.service.MemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 모든 페이지(@Controller) 응답에 현재 로그인 회원을 model attribute "member"로 자동 주입한다.
 * 비로그인 또는 조회 실패 시 null. 헤더 fragment 등에서 발생하던 NPE를 근본 차단한다.
 * @RestController 는 제외(annotations 필터). 개별 컨트롤러가 동일 키로 덮어쓸 수 있다.
 */
@ControllerAdvice(annotations = Controller.class) /* 해석: 컨트롤러 도우미, 기능: 여러 컨트롤러에 공통 처리(@ModelAttribute 등)를 적용 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class CurrentMemberModelAdvice {

    private final MemberService memberService;

    @ModelAttribute("member") /* 해석: 모델 속성, 기능: 이 메서드 결과를 모든 페이지 응답에 공통 값으로 넣음 */
    public MemberDTO currentMember(@AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails userDetails) {
        if (userDetails == null) return null;
        try {
            return memberService.getMember(userDetails.getLoginId());
        } catch (Exception e) {
            log.debug("현재 회원 조회 실패: {}", e.getMessage());
            return null;
        }
    }
}
