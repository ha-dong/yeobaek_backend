package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.TogetherDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper /* 해석: MyBatis 매퍼, 기능: 같은 이름 XML 의 SQL 과 연결된 구현을 자동으로 만들어 Bean 등록 */
public interface TogetherMapper {
    public void insert(TogetherDTO togetherDTO);
    public Optional<TogetherDTO> selectById(Long id);
    public List<TogetherDTO> selectAll(@Param("viewerId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long viewerId); //보는 사람 번호 → XML #{viewerId} 로 joined 계산
    public Long selectHostId(Long id);
    public int selectMemberCount(Long id);
    // 모임 한 줄을 잠그면서 번호 조회 (동시 입장 · 나가기를 한 명씩 처리)
    public Long selectIdForUpdate(Long id);
    public void update(TogetherDTO togetherDTO);
    public void updateStatus(@Param("id") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long id, @Param("togetherStatus") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ String togetherStatus);
    public void updateStatusToEnded();

}