package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.dto.TogetherDTO;
import com.app.yeoback_backend.mapper.TogetherMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository /* 해석: 저장소(DB 담당 직원), 기능: Bean 으로 등록 + DB 오류를 Spring 공통 오류로 바꿔 줌 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class TogetherDAO {
    private final TogetherMapper togetherMapper;

    // 모임 만들기 (끝나면 togetherDTO 의 id 에 새 번호가 들어옴)
    public void save(TogetherDTO togetherDTO) {
        togetherMapper.insert(togetherDTO);
    }
    // 모임 한 개 보기
    public Optional<TogetherDTO> findById(Long id) {
        return togetherMapper.selectById(id);
    }
    // 모임 목록
    public List<TogetherDTO> findAll(Long viewerId) { // 보는 사람 번호를 같이 넘김 → 목록 "참여 중" 표시
        return togetherMapper.selectAll(viewerId);
    }
    // 모임장 번호
    public Long findHostId(Long id) {
        return togetherMapper.selectHostId(id);
    }
    // 지금 인원
    public int findMemberCount(Long id) {
        return togetherMapper.selectMemberCount(id);
    }
    // 모임 잠그기
    public void lock(Long id) {
        togetherMapper.selectIdForUpdate(id);
    }
    // 모임 고치기
    public void update(TogetherDTO togetherDTO) {
        togetherMapper.update(togetherDTO);
    }
    // 상태 바꾸기
    public void updateStatus(Long id, String togetherStatus) {
        togetherMapper.updateStatus(id, togetherStatus);
    }
    // 조용한 모임 끝내기
    public void updateStatusToEnded() {
        togetherMapper.updateStatusToEnded();
    }
}