// // [지도] //추가 카카오api 넣어야함 · 티맵api 넣어야함 · 구글api 넣어야함
// // 길 안내 회사에 전화하는 담당. 키는 application.yaml 의 map: 아래에 넣어요 (코드에 직접 쓰지 않기).
// package com.app.yeoback_backend.service.map;
//
// import com.app.yeoback_backend.dto.map.LatLngDTO;
// import com.fasterxml.jackson.databind.JsonNode;                        // 외부 API 의 JSON 을 칸 이름으로 꺼내 읽기
// import org.springframework.beans.factory.annotation.Value;             // application.yaml 값을 꺼내 넣어 줌
// import org.springframework.http.MediaType;                             // "JSON 으로 보낼게요" 표시
// import org.springframework.http.client.SimpleClientHttpRequestFactory; // 연결 · 응답 제한 시간 설정
// import org.springframework.stereotype.Component;                       // Spring 에 부품으로 등록
// import org.springframework.web.client.RestClient;                      // 서버에서 다른 서버로 요청 보내는 도구
//
// import java.util.ArrayList;
// import java.util.List;
// import java.util.Map;
//
// @Component
// public class RouteClient {
//     // 한 구간(A → B)의 결과
//     public record Leg(List<LatLngDTO> path, long meters, long seconds) {
//     }
//
//     private final RestClient http;
//     private final String kakaoKey;
//     private final String tmapKey;
//     private final String googleKey;
//
//     public RouteClient(RestClient.Builder builder,
//                        @Value("${map.kakao-rest-key:}") String kakaoKey,       // 카카오api 넣어야함 (REST API 키)
//                        @Value("${map.tmap-app-key:}") String tmapKey,          // 티맵api 넣어야함
//                        @Value("${map.google-server-key:}") String googleKey) { // 구글api 넣어야함
//         SimpleClientHttpRequestFactory timeout = new SimpleClientHttpRequestFactory();
//         timeout.setConnectTimeout(2000); // 2초 안에 연결
//         timeout.setReadTimeout(4000);    // 4초 안에 응답
//         this.http = builder.requestFactory(timeout).build();
//         this.kakaoKey = kakaoKey;
//         this.tmapKey = tmapKey;
//         this.googleKey = googleKey;
//     }
//
//     // 한국 자동차: 카카오모빌리티
//     public Leg kakaoCar(LatLngDTO from, LatLngDTO to) {
//         requireKey(kakaoKey); // 카카오api 넣어야함
//         String url = "https://apis-navi.kakaomobility.com/v1/directions"
//                 + "?origin=" + from.lng() + "," + from.lat()
//                 + "&destination=" + to.lng() + "," + to.lat();
//         JsonNode body = http.get().uri(url)
//                 .header("Authorization", "KakaoAK " + kakaoKey)
//                 .retrieve().body(JsonNode.class);
//
//         JsonNode route = body.path("routes").path(0);
//         if (route.path("result_code").asInt(-1) != 0) throw new IllegalStateException("no route");
//
//         List<LatLngDTO> path = new ArrayList<>();
//         for (JsonNode section : route.path("sections")) {
//             for (JsonNode road : section.path("roads")) {
//                 JsonNode v = road.path("vertexes"); // [경도, 위도, 경도, 위도, ...]
//                 for (int i = 0; i + 1 < v.size(); i += 2) {
//                     path.add(new LatLngDTO(v.get(i + 1).asDouble(), v.get(i).asDouble()));
//                 }
//             }
//         }
//         JsonNode summary = route.path("summary");
//         return leg(path, summary.path("distance").asLong(), summary.path("duration").asLong());
//     }
//
//     // 한국 도보: TMAP (카카오 도보는 제휴사 전용)
//     public Leg tmapWalk(LatLngDTO from, LatLngDTO to) {
//         requireKey(tmapKey); // 티맵api 넣어야함
//         Map<String, Object> request = Map.of(
//                 "startX", from.lng(), "startY", from.lat(),
//                 "endX", to.lng(), "endY", to.lat(),
//                 "startName", "start", "endName", "end",
//                 "reqCoordType", "WGS84GEO", "resCoordType", "WGS84GEO");
//         JsonNode body = http.post().uri("https://apis.openapi.sk.com/tmap/routes/pedestrian?version=1")
//                 .header("appKey", tmapKey)
//                 .contentType(MediaType.APPLICATION_JSON).body(request)
//                 .retrieve().body(JsonNode.class);
//
//         List<LatLngDTO> path = new ArrayList<>();
//         for (JsonNode feature : body.path("features")) {
//             if ("LineString".equals(feature.path("geometry").path("type").asText())) {
//                 addLine(path, feature.path("geometry").path("coordinates"));
//             }
//         }
//         JsonNode total = body.path("features").path(0).path("properties");
//         return leg(path, total.path("totalDistance").asLong(), total.path("totalTime").asLong());
//     }
//
//     // 해외 자동차 · 도보: Google Routes
//     public Leg google(LatLngDTO from, LatLngDTO to, boolean walk) {
//         requireKey(googleKey); // 구글api 넣어야함
//         Map<String, Object> request = Map.of(
//                 "origin", googlePoint(from),
//                 "destination", googlePoint(to),
//                 "travelMode", walk ? "WALK" : "DRIVE",
//                 "polylineEncoding", "GEO_JSON_LINESTRING");
//         JsonNode body = http.post().uri("https://routes.googleapis.com/directions/v2:computeRoutes")
//                 .header("X-Goog-Api-Key", googleKey)
//                 .header("X-Goog-FieldMask", "routes.distanceMeters,routes.duration,routes.polyline")
//                 .contentType(MediaType.APPLICATION_JSON).body(request)
//                 .retrieve().body(JsonNode.class);
//
//         JsonNode route = body.path("routes").path(0);
//         List<LatLngDTO> path = new ArrayList<>();
//         addLine(path, route.path("polyline").path("geoJsonLinestring").path("coordinates"));
//         String seconds = route.path("duration").asText("0s").replace("s", ""); // "123s" → "123"
//         return leg(path, route.path("distanceMeters").asLong(), Math.round(Double.parseDouble(seconds)));
//     }
//
//     private void addLine(List<LatLngDTO> path, JsonNode coordinates) {
//         for (JsonNode c : coordinates) path.add(new LatLngDTO(c.path(1).asDouble(), c.path(0).asDouble()));
//     }
//
//     private Map<String, Object> googlePoint(LatLngDTO p) {
//         return Map.of("location", Map.of("latLng", Map.of("latitude", p.lat(), "longitude", p.lng())));
//     }
//
//     private Leg leg(List<LatLngDTO> path, long meters, long seconds) {
//         if (path.isEmpty()) throw new IllegalStateException("empty route");
//         return new Leg(path, meters, seconds);
//     }
//
//     private void requireKey(String key) {
//         if (key == null || key.isBlank()) throw new IllegalStateException("api key is empty");
//     }
// }
