// // [지도] //추가 카카오api 넣어야함
// // 길 안내 총괄: 한국/해외, 자동차/도보를 보고 전화할 회사를 골라요.
// // 경유지는 A→B, B→C 처럼 구간을 나눠 부르고 이어 붙여요.
// package com.app.yeoback_backend.service.map;
//
// import com.app.yeoback_backend.common.exception.ApiException;
// import com.app.yeoback_backend.dto.map.LatLngDTO;
// import com.app.yeoback_backend.dto.map.RouteRequestDTO;
// import com.app.yeoback_backend.dto.map.RouteResultDTO;
// import lombok.RequiredArgsConstructor;
// import lombok.extern.slf4j.Slf4j; // log 변수 자동 생성
// import org.springframework.http.HttpStatus;
// import org.springframework.stereotype.Service;
//
// import java.util.ArrayList;
// import java.util.List;
//
// @Service
// @RequiredArgsConstructor
// @Slf4j
// public class RouteService {
//     private static final int MAX_STOPS = 10; // 외부 API 요금 · 대기 시간 보호
//
//     private final RouteClient routeClient;
//
//     public RouteResultDTO getRoute(RouteRequestDTO request) {
//         check(request);
//         List<LatLngDTO> stops = request.stops();
//         boolean walk = "walk".equals(request.mode());
//         boolean korea = request.country() != null && !request.country().isBlank()
//                 ? "KR".equalsIgnoreCase(request.country())
//                 : stops.stream().allMatch(this::inKorea);
//
//         List<LatLngDTO> path = new ArrayList<>();
//         long meters = 0;
//         long seconds = 0;
//         boolean approximate = false;
//
//         for (int i = 0; i + 1 < stops.size(); i++) {
//             LatLngDTO from = stops.get(i);
//             LatLngDTO to = stops.get(i + 1);
//             try {
//                 RouteClient.Leg leg = !korea ? routeClient.google(from, to, walk)
//                         : walk ? routeClient.tmapWalk(from, to)
//                         : routeClient.kakaoCar(from, to);
//                 path.addAll(leg.path());
//                 meters += leg.meters();
//                 seconds += leg.seconds();
//             } catch (RuntimeException e) {
//                 // 키가 없거나 외부 API 실패 → 이 구간만 직선 (좌표 · 키가 남지 않게 예외 종류만 기록)
//                 log.warn("route fallback: {}", e.getClass().getSimpleName());
//                 path.add(from);
//                 path.add(to);
//                 meters += straightMeters(from, to);
//                 approximate = true;
//             }
//         }
//         // 직선이 섞이면 걸리는 시간은 알 수 없어서 null
//         return new RouteResultDTO(path, meters, approximate ? null : seconds, approximate);
//     }
//
//     private void check(RouteRequestDTO request) {
//         List<LatLngDTO> stops = request.stops();
//         if (stops == null || stops.size() < 2 || stops.size() > MAX_STOPS) {
//             throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "들를 곳은 2곳부터 10곳까지예요.");
//         }
//         if (!"car".equals(request.mode()) && !"walk".equals(request.mode())) {
//             throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "자동차 또는 도보를 골라 주세요.");
//         }
//         for (LatLngDTO p : stops) {
//             if (p == null || p.lat() == null || p.lng() == null || Math.abs(p.lat()) > 90 || Math.abs(p.lng()) > 180) {
//                 throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "좌표가 올바르지 않아요.");
//             }
//         }
//     }
//
//     // 나라 코드가 없을 때만 쓰는 대략적인 네모. 네모에 걸리는 일본(대마도 · 후쿠오카 쪽)은 제외
//     private boolean inKorea(LatLngDTO p) {
//         boolean box = p.lat() >= 33 && p.lat() <= 38.7 && p.lng() >= 124.5 && p.lng() <= 132;
//         boolean japan = p.lat() < 35 && p.lng() > 129;
//         return box && !japan;
//     }
//
//     // 둥근 지구 위 두 점의 직선거리 (하버사인 공식)
//     private long straightMeters(LatLngDTO a, LatLngDTO b) {
//         double dLat = Math.toRadians(b.lat() - a.lat());
//         double dLng = Math.toRadians(b.lng() - a.lng());
//         double h = Math.pow(Math.sin(dLat / 2), 2)
//                 + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat())) * Math.pow(Math.sin(dLng / 2), 2);
//         return Math.round(2 * 6_371_000 * Math.asin(Math.sqrt(h)));
//     }
// }
