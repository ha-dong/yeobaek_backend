package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.dto.TogetherMemberDTO;
import com.app.yeoback_backend.mapper.TogetherMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository /* 해석: 저장소(DB 담당 직원), 기능: Bean 으로 등록 + DB 오류를 Spring 공통 오류로 바꿔 줌 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class TogetherMemberDAO {
    private final TogetherMemberMapper togetherMemberMapper;
    // 모임에 참여시키기
    public void save(TogetherMemberDTO togetherMemberDTO) {
        togetherMemberMapper.insert(togetherMemberDTO);
    }
    // 참여 기록 한 개 보기
    public Optional<TogetherMemberDTO> findById(Long id) {
        return togetherMemberMapper.selectById(id);
    }
    // 이 회원이 이 모임에 이미 들어와 있는지 찾기
    public Optional<TogetherMemberDTO> findByTogetherIdAndMemberId(Long togetherId, Long memberId) {
        return togetherMemberMapper.selectByTogetherIdAndMemberId(togetherId, memberId);
    }
    // 모임의 참여자 목록
    public List<TogetherMemberDTO> findAllByTogetherId(Long togetherId) {
        return togetherMemberMapper.selectAllByTogetherId(togetherId);
    }
    // 지금 인원
    public int findHeadcount(Long togetherId) {
        return togetherMemberMapper.selectHeadcount(togetherId);
    }
    // 모임에서 나가기
    public void delete(Long togetherId, Long memberId) {
        togetherMemberMapper.delete(togetherId, memberId);
    }
}