package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.common.enumeration.OAuthProvider;
import com.app.yeoback_backend.domain.OAuthVO;
import com.app.yeoback_backend.dto.MemberDTO;
import com.app.yeoback_backend.mapper.OAuthMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository /* 해석: 저장소(DB 담당 직원), 기능: Bean 으로 등록 + DB 오류를 Spring 공통 오류로 바꿔 줌 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class OAuthDAO {
    private final OAuthMapper oAuthMapper;

    //    회원가입
    public void save(OAuthVO oAuthVO){
        oAuthMapper.insert(oAuthVO);
    }
    //    공급자 + 공급자 고유 id 로 조회
    public Optional<MemberDTO> findMemberByProviderId(OAuthProvider provider, String providerId){
        return oAuthMapper.selectMemberByProviderId(provider, providerId);
    }
    //    이메일로 조회
    public Optional<MemberDTO> findMemberByMemberLoginId(String loginId, OAuthProvider provider){
        return oAuthMapper.selectMemberByLoginId(loginId, provider);
    }
}

