// [지도] //추가 카카오api 넣어야함
// 서비스 대신 DB 심부름을 하는 곳
package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.dto.map.PlaceDTO;
import com.app.yeoback_backend.mapper.PlaceMapper;
import lombok.RequiredArgsConstructor;            // final 필드를 채우는 생성자 자동 생성
import org.springframework.stereotype.Repository; // "DB 담당" 이라고 Spring 에 등록

import java.util.List;

@Repository /* 해석: 저장소(DB 담당 직원), 기능: Bean 으로 등록 + DB 오류를 Spring 공통 오류로 바꿔 줌 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class PlaceDAO {
    private final PlaceMapper placeMapper;

    public Long saveIfAbsent(PlaceDTO placeDTO) {
        return placeMapper.insertIfAbsent(placeDTO);
    }

    public Long findId(String provider, String providerPlaceId) {
        return placeMapper.selectIdByProviderPlaceId(provider, providerPlaceId);
    }

    public List<PlaceDTO> findByIds(List<Long> ids) {
        return placeMapper.selectByIds(ids);
    }
}
