package com.app.yeoback_backend.service;

import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.MemberDTO;
import com.app.yeoback_backend.repository.MemberDAO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service /* 해석: 서비스(업무 직원), 기능: 이 클래스를 업무 담당 Bean 으로 등록 → 다른 곳에 주입됨 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class CustomUserDetailService implements UserDetailsService {
    private final MemberDAO memberDAO;

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public UserDetails loadUserByUsername(String loginId) throws UsernameNotFoundException {
        MemberDTO memberDTO = memberDAO.findMemberByLoginId(loginId)
                .orElseThrow(() -> new UsernameNotFoundException("소유자를 찾을 수 없습니다."));
        return new CustomUserDetails(memberDTO, loginId);
    }
}

