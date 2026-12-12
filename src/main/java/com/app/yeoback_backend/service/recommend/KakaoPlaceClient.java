package com.app.yeoback_backend.service.recommend;

import com.app.yeoback_backend.util.PlaceScorer.Candidate;
import com.app.yeoback_backend.util.PlaceScorer.LatLng;
import com.app.yeoback_backend.util.PlaceScorer.PlaceKind;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 한국 장소 검색: 카카오 로컬 카테고리 검색 (GET /v2/local/search/category.json)
 *  키: application.yaml kakao.rest-key (길찾기와 같은 REST API 키)
 *  음식점 · 카페 · 관광명소 · 문화시설을 한 번씩, 15곳씩 → 추천 1번에 4건 (무료: 하루 100,000건)
 *  카카오는 평점 · 영업시간을 주지 않는다 → 점수에서 평판은 중립, 영업시간은 '모름'
 */
@Slf4j
@Component
public class KakaoPlaceClient implements PlaceSearchClient {
    private static final List<String> CATEGORIES = List.of("FD6", "CE7", "AT4", "CT1");
    private static final int PAGE_SIZE = 15;

    private final String restKey;
    private final RestClient http = RecommendHttp.restClient("https://dapi.kakao.com", 5_000);

    public KakaoPlaceClient(@Value("${kakao.rest-key:}") String restKey) {
        this.restKey = restKey == null ? "" : restKey.trim();
    }

    @Override
    public String name() {
        return "kakao";
    }

    @Override
    public boolean available() {
        return !restKey.isEmpty();
    }

    @Override
    public boolean supports(boolean inKorea) {
        return inKorea;
    }

    @Override
    public List<Found> search(LatLng center, int radiusM) {
        List<Found> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String code : CATEGORIES) {
            try {
                JsonNode res = http.get()
                        .uri(b -> b.path("/v2/local/search/category.json")
                                .queryParam("category_group_code", code)
                                .queryParam("x", center.lng())
                                .queryParam("y", center.lat())
                                .queryParam("radius", Math.min(radiusM, 20_000))
                                .queryParam("sort", "accuracy")
                                .queryParam("size", PAGE_SIZE)
                                .build())
                        .header("Authorization", "KakaoAK " + restKey)
                        .retrieve()
                        .body(JsonNode.class);
                if (res == null) continue;
                for (JsonNode d : res.path("documents")) {
                    String id = d.path("id").asText("");
                    if (id.isEmpty() || !seen.add(id)) continue;
                    double lat = d.path("y").asDouble(Double.NaN);
                    double lng = d.path("x").asDouble(Double.NaN);
                    if (Double.isNaN(lat) || Double.isNaN(lng)) continue;
                    String road = d.path("road_address_name").asText("");
                    String address = road.isBlank() ? d.path("address_name").asText("") : road;
                    Candidate c = new Candidate(id, d.path("place_name").asText(""), new LatLng(lat, lng),
                            PlaceKind.fromKakao(d.path("category_group_code").asText(code)), null, null, null);
                    result.add(new Found(c, address, id, null));
                }
            } catch (Exception e) {
                log.warn("kakao place search failed ({}): {}", code, e.getMessage());
            }
        }
        return result;
    }
}
