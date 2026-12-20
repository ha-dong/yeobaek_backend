package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.TogetherDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TogetherMapper {
    public void insert(TogetherDTO togetherDTO);
    public Optional<TogetherDTO> selectById(Long id);
    public List<TogetherDTO> selectAll(@Param("viewerId") Long viewerId); //보는 사람 번호 → XML #{viewerId} 로 joined 계산
    // 지도에 보이는 영역 안의 모임 (장소를 고른 모임만, 끝난 모임 제외)
    public List<TogetherDTO> selectInBounds(@Param("viewerId") Long viewerId,
                                            @Param("swLat") double swLat, @Param("swLng") double swLng,
                                            @Param("neLat") double neLat, @Param("neLng") double neLng,
                                            @Param("limit") int limit);
    // 장소를 지도에서 고르지 않은 모임 (끝난 모임 제외)
    public List<TogetherDTO> selectWithoutPlace(@Param("viewerId") Long viewerId, @Param("limit") int limit);
    public Long selectHostId(Long id);
    public int selectMemberCount(Long id);
    // 모임 한 줄을 잠그면서 번호 조회 (동시 입장 · 나가기를 한 명씩 처리)
    public Long selectIdForUpdate(Long id);
    public void update(TogetherDTO togetherDTO);
    public void updateStatus(@Param("id") Long id, @Param("togetherStatus") String togetherStatus);
    public List<Long> updateStatusToEnded(); // 모임 마감 채팅 막기: void → 끝낸 모임 번호들 (대화방에 알리려고)
    public List<TogetherDTO> selectEndedByMember(@Param("viewerId") Long viewerId, @Param("limit") int limit); // 끝난 모임 수첩 저장: 내가 참여했던 끝난 모임

}