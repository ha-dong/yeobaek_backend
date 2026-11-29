package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.MemberSettingDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper /* 해석: MyBatis 매퍼, 기능: 같은 이름 XML 의 SQL 과 연결된 구현을 자동으로 만들어 Bean 등록 */
public interface MemberSettingMapper {
    // 기본값으로 설정 행 만들기 (이미 있으면 그대로)
    void insertDefault(Long memberId);
    // 설정 조회
    Optional<MemberSettingDTO> selectByMemberId(Long memberId);
    // 설정 수정 (null 인 항목은 그대로)
    void update(MemberSettingDTO setting);

    // 여행 취향
    List<String> selectPreferenceNames(Long memberId);
    List<Long> selectPreferenceIdsByNames(@Param("names") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ List<String> names);
    void deletePreferences(Long memberId);
    void insertPreferences(@Param("memberId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long memberId, @Param("ids") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ List<Long> ids);

    // 여행 키워드
    List<String> selectVibeNames(Long memberId);
    List<Long> selectVibeIdsByNames(@Param("names") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ List<String> names);
    void deleteVibes(Long memberId);
    void insertVibes(@Param("memberId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long memberId, @Param("ids") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ List<Long> ids);
}
