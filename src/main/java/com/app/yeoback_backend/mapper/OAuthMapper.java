package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.common.enumeration.OAuthProvider;
import com.app.yeoback_backend.domain.OAuthVO;
import com.app.yeoback_backend.dto.MemberDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper /* 해석: MyBatis 매퍼, 기능: 같은 이름 XML 의 SQL 과 연결된 구현을 자동으로 만들어 Bean 등록 */
public interface OAuthMapper {
    //    회원가입
    public void insert(OAuthVO oAuthVO);
    //    이메일로 조회
    public Optional<MemberDTO> selectMemberByLoginId(@Param("loginId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ String loginId,
                                                         @Param("provider") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ OAuthProvider provider);
    //    공급자 + 공급자 측 고유 id 로 연동된 회원 조회
    public Optional<MemberDTO> selectMemberByProviderId(@Param("provider") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ OAuthProvider provider,
                                                        @Param("providerId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ String providerId);
}

