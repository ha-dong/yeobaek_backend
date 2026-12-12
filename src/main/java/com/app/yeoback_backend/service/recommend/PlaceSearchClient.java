package com.app.yeoback_backend.service.recommend;

import com.app.yeoback_backend.util.PlaceScorer.Candidate;
import com.app.yeoback_backend.util.PlaceScorer.LatLng;

import java.util.List;

/**
 * 장소 검색 공급자 한 곳 (한국: 카카오 로컬 · 해외: 구글 Places)
 * RecommendService 가 빈 시간의 앞뒤 장소가 한국 안인지로 공급자를 고른다.
 */
public interface PlaceSearchClient {

    /** 응답의 provider 값 (kakao · google) */
    String name();

    /** 키가 설정돼 있는지 */
    boolean available();

    /** 이 지역을 처리하는지 */
    boolean supports(boolean inKorea);

    /** center 에서 radiusM 안의 들를 만한 장소. 실패하면 빈 목록 (예외를 밖으로 던지지 않는다) */
    List<Found> search(LatLng center, int radiusM);

    /** 검색된 장소 하나: 점수 계산용 후보 + 일정에 추가할 때 필요한 정보 */
    record Found(Candidate candidate, String address, String kakaoPlaceId, String googlePlaceId) {}
}
