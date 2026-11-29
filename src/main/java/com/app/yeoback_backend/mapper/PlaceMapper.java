// [지도] //추가 카카오api 넣어야함
// Java 와 PlaceMapper.xml(SQL) 을 이어 주는 통역 창구
package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.map.PlaceDTO;
import org.apache.ibatis.annotations.Mapper; // 이 인터페이스를 같은 이름의 XML 과 연결
import org.apache.ibatis.annotations.Param;  // XML 의 #{이름} 과 파라미터 연결

import java.util.List;

@Mapper /* 해석: MyBatis 매퍼, 기능: 같은 이름 XML 의 SQL 과 연결된 구현을 자동으로 만들어 Bean 등록 */
public interface PlaceMapper {
    // 새로 저장되면 새 번호, 이미 있는 장소면 null
    Long insertIfAbsent(PlaceDTO placeDTO);
    Long selectIdByProviderPlaceId(@Param("provider") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ String provider, @Param("providerPlaceId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ String providerPlaceId);
    List<PlaceDTO> selectByIds(@Param("ids") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ List<Long> ids);
}
