package com.app.yeoback_backend.service.recommend;

import com.app.yeoback_backend.util.PlaceScorer.Candidate;
import com.app.yeoback_backend.util.PlaceScorer.LatLng;
import com.app.yeoback_backend.util.PlaceScorer.OpenPeriod;
import com.app.yeoback_backend.util.PlaceScorer.PlaceKind;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 해외 장소 검색: Google Places API (New) Nearby Search (POST /v1/places:searchNearby)
 *  키: application.yaml google.maps.api-key (서버 키. Cloud 콘솔에서 'Places API (New)' 를 허용해야 한다)
 *  추천 1번에 1건, 최대 20곳.
 *  평점 · 리뷰 수 · 영업시간을 받으므로 'Nearby Search Enterprise' 로 과금된다 (무료: 한 달 1,000건)
 */
@Slf4j
@Component
public class GooglePlaceClient implements PlaceSearchClient {
    private static final String FIELD_MASK = String.join(",",
            "places.id", "places.displayName", "places.formattedAddress", "places.location",
            "places.types", "places.primaryType", "places.businessStatus",
            "places.rating", "places.userRatingCount", "places.regularOpeningHours");
    private static final List<String> TYPES = List.of(
            "restaurant", "cafe", "bakery", "tourist_attraction", "museum", "art_gallery", "park");

    private final String apiKey;
    private final RestClient http = RecommendHttp.restClient("https://places.googleapis.com", 5_000);

    public GooglePlaceClient(@Value("${google.maps.api-key:}") String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    @Override
    public String name() {
        return "google";
    }

    @Override
    public boolean available() {
        return !apiKey.isEmpty();
    }

    @Override
    public boolean supports(boolean inKorea) {
        return !inKorea;
    }

    @Override
    public List<Found> search(LatLng center, int radiusM) {
        Map<String, Object> body = Map.of(
                "includedTypes", TYPES,
                "maxResultCount", 20,
                "languageCode", "ko",
                "locationRestriction", Map.of("circle", Map.of(
                        "center", Map.of("latitude", center.lat(), "longitude", center.lng()),
                        "radius", (double) Math.min(radiusM, 50_000))));
        List<Found> result = new ArrayList<>();
        try {
            JsonNode res = http.post()
                    .uri("/v1/places:searchNearby")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Goog-Api-Key", apiKey)
                    .header("X-Goog-FieldMask", FIELD_MASK)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            if (res == null) return result;
            for (JsonNode p : res.path("places")) {
                String status = p.path("businessStatus").asText("OPERATIONAL");
                if (!status.equals("OPERATIONAL")) continue; // 임시 · 영구 휴업
                String id = p.path("id").asText("");
                JsonNode loc = p.path("location");
                if (id.isEmpty() || !loc.has("latitude") || !loc.has("longitude")) continue;

                List<String> types = new ArrayList<>();
                if (p.hasNonNull("primaryType")) types.add(p.path("primaryType").asText());
                p.path("types").forEach(t -> types.add(t.asText()));

                Candidate c = new Candidate(id, p.path("displayName").path("text").asText(""),
                        new LatLng(loc.path("latitude").asDouble(), loc.path("longitude").asDouble()),
                        PlaceKind.fromGoogle(types),
                        p.hasNonNull("rating") ? p.path("rating").asDouble() : null,
                        p.hasNonNull("userRatingCount") ? p.path("userRatingCount").asInt() : null,
                        periods(p.path("regularOpeningHours")));
                result.add(new Found(c, p.path("formattedAddress").asText(""), null, id));
            }
        } catch (Exception e) {
            log.warn("google place search failed: {}", e.getMessage());
        }
        return result;
    }

    /** regularOpeningHours.periods → OpenPeriod (구글 day: 0 = 일요일). 없으면 null = 모름 */
    private static List<OpenPeriod> periods(JsonNode hours) {
        JsonNode periods = hours.path("periods");
        if (!periods.isArray() || periods.isEmpty()) return null;
        List<OpenPeriod> list = new ArrayList<>();
        for (JsonNode p : periods) {
            JsonNode open = p.path("open");
            if (!open.has("day")) continue;
            LocalTime openAt = LocalTime.of(open.path("hour").asInt(0), open.path("minute").asInt(0));
            JsonNode close = p.path("close");
            LocalTime closeAt = close.has("hour")
                    ? LocalTime.of(close.path("hour").asInt(0), close.path("minute").asInt(0))
                    : null; // 닫는 시각이 없으면 24시간 영업
            list.add(new OpenPeriod(googleDay(open.path("day").asInt()), openAt, closeAt));
        }
        return list.isEmpty() ? null : list;
    }

    private static DayOfWeek googleDay(int day) {
        return day == 0 ? DayOfWeek.SUNDAY : DayOfWeek.of(Math.min(Math.max(day, 1), 6));
    }
}
