// [지도] //추가 카카오api 넣어야함
// 서비스 대신 DB 심부름을 하는 곳
package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.dto.map.PlaceDTO;
import com.app.yeoback_backend.mapper.PlaceMapper;
import lombok.RequiredArgsConstructor;            // final 필드를 채우는 생성자 자동 생성
import org.springframework.stereotype.Repository; // "DB 담당" 이라고 Spring 에 등록

import java.util.List;

@Repository
@RequiredArgsConstructor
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
