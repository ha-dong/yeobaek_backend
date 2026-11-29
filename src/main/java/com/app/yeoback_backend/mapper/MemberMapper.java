package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.MemberDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper /* 해석: MyBatis 매퍼, 기능: 같은 이름 XML 의 SQL 과 연결된 구현을 자동으로 만들어 Bean 등록 */
public interface MemberMapper {
    // 회원가입
    void insert(MemberDTO memberDTO);
    // 회원 권한 저장 (id, memberRole 사용)
    void insertRole(MemberDTO memberDTO);
    // id로 조회
    Optional<MemberDTO> selectById(Long id);
    // 이메일 혹은 핸드폰 조회 (활동 중인 회원)
    Optional<MemberDTO> selectMemberByLoginId(String loginId);
    // 이메일 혹은 핸드폰 가입 여부
    int countByLoginId(String loginId);
    // 닉네임 사용 수
    int countByAlias(String alias);
    // 프로필 수정 (닉네임 · 소개)
    void updateProfile(@Param("id") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long id, @Param("alias") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ String alias, @Param("bio") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ String bio);
    // 비밀번호 변경
    void updatePassword(@Param("id") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long id, @Param("memberPassword") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ String memberPassword);
}
