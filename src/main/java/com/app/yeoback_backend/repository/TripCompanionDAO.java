package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.common.enumeration.CompanionStatus;
import com.app.yeoback_backend.dto.SharedTripDTO;
import com.app.yeoback_backend.dto.TripCompanionDTO;
import com.app.yeoback_backend.mapper.TripCompanionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TripCompanionDAO {
    private final TripCompanionMapper tripCompanionMapper;
    // 동행 추가
    public void save(TripCompanionDTO tripCompanionDTO) {
        tripCompanionMapper.insert(tripCompanionDTO);
    }
    // 여행의 동행 목록
    public List<TripCompanionDTO> findAllByTripId(Long tripId) {
        return tripCompanionMapper.selectAllByTripId(tripId);
    }
    // 동행으로 넣을 회원의 닉네임 (활동 중인 회원만)
    public Optional<String> findActiveMemberAlias(Long memberId) {
        return tripCompanionMapper.selectActiveMemberAlias(memberId);
    }
    // 내가 동행으로 들어간 여행 (pending: 받은 초대, done: 함께하는 여행)
    public List<SharedTripDTO> findShared(Long memberId, CompanionStatus status) {
        return tripCompanionMapper.selectShared(memberId, status);
    }
    // 여행 줄 잠그기
    public void lockTrip(Long tripId) {
        tripCompanionMapper.lockTrip(tripId);
    }
    // 초대 상태 바꾸기 → 바뀐 줄 수
    public int changeStatus(Long tripId, Long memberId, CompanionStatus from, CompanionStatus to) {
        return tripCompanionMapper.updateStatus(tripId, memberId, from, to);
    }
    // 여행의 동행 전체 삭제 (수정할 때 지우고 다시 저장)
    public void deleteAllByTripId(Long tripId) {
        tripCompanionMapper.deleteAllByTripId(tripId);
    }
}