package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.TogetherMemberDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper /* 해석: MyBatis 매퍼, 기능: 같은 이름 XML 의 SQL 과 연결된 구현을 자동으로 만들어 Bean 등록 */
public interface TogetherMemberMapper {
    // 모임에 참여시키기(모임장은 host, 참여자는 member) (DB enum together_role 이 소문자)
    public void insert(TogetherMemberDTO togetherMemberDTO);
    // 참여 기록 한 개 보기
    public Optional<TogetherMemberDTO> selectById(Long id);
    // 이 회원이 이 모임에 이미 들어와 있는지 찾기
    public Optional<TogetherMemberDTO> selectByTogetherIdAndMemberId(@Param("togetherId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long togetherId, @Param("memberId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long memberId);
    // 모임의 참여자 목록
    public List<TogetherMemberDTO> selectAllByTogetherId(Long togetherId);
    // 지금 인원
    public int selectHeadcount(Long togetherId);
    // 모임에서 나가기
    public void delete(@Param("togetherId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long togetherId, @Param("memberId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long memberId);
}