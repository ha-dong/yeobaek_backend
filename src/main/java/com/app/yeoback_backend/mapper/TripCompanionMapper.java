package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.common.enumeration.CompanionStatus;
import com.app.yeoback_backend.dto.SharedTripDTO;
import com.app.yeoback_backend.dto.TripCompanionDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TripCompanionMapper {
    // 동행 추가
    public void insert(TripCompanionDTO tripCompanionDTO);
    // 여행의 동행 목록
    public List<TripCompanionDTO> selectAllByTripId(Long tripId);
    // 동행으로 넣을 회원의 닉네임 (활동 중인 회원만)
    public Optional<String> selectActiveMemberAlias(Long memberId);
    // 내가 동행으로 들어간 여행 (pending: 받은 초대, done: 함께하는 여행). 작성 중인 여행도 보인다
    public List<SharedTripDTO> selectShared(@Param("memberId") Long memberId, @Param("status") CompanionStatus status);
    // 여행 줄 잠그기 (여행 수정과 초대 상태 변경이 겹치지 않게)
    public Long lockTrip(Long tripId);
    // 초대 상태 바꾸기 → 바뀐 줄 수 (from 상태가 아니면 0)
    public int updateStatus(@Param("tripId") Long tripId, @Param("memberId") Long memberId,
                            @Param("from") CompanionStatus from, @Param("to") CompanionStatus to);
    // 여행의 동행 전체 삭제
    public void deleteAllByTripId(Long tripId);
}