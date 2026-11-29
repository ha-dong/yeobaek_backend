package com.app.yeoback_backend.service;

import com.app.yeoback_backend.dto.TogetherMemberDTO;
import com.app.yeoback_backend.repository.TogetherMemberDAO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service /* 해석: 서비스(업무 직원), 기능: 이 클래스를 업무 담당 Bean 으로 등록 → 다른 곳에 주입됨 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class TogetherMemberService {
    private final TogetherMemberDAO togetherMemberDAO;
    //모임 참여자 목록 닉네임으로만 보이게
    public List<TogetherMemberDTO> getMembers(Long togetherId) {
        return togetherMemberDAO.findAllByTogetherId(togetherId);
    }
}