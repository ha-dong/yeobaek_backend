package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.dto.TogetherDTO;
import com.app.yeoback_backend.mapper.TogetherMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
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
    // 지도 영역 안의 모임
    public List<TogetherDTO> findInBounds(Long viewerId, double swLat, double swLng, double neLat, double neLng, int limit) {
        return togetherMapper.selectInBounds(viewerId, swLat, swLng, neLat, neLng, limit);
    }
    // 장소를 고르지 않은 모임
    public List<TogetherDTO> findWithoutPlace(Long viewerId, int limit) {
        return togetherMapper.selectWithoutPlace(viewerId, limit);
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
    public List<Long> updateStatusToEnded() { // 모임 마감 채팅 막기: void → 끝낸 모임 번호들
        return togetherMapper.updateStatusToEnded();
    }

    public List<TogetherDTO> findEndedByMember(Long viewerId, int limit) { // 끝난 모임 수첩 저장: 내가 참여했던 끝난 모임
        return togetherMapper.selectEndedByMember(viewerId, limit);
    }
}