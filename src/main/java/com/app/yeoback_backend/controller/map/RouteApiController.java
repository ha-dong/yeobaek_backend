// // [지도] //추가 카카오api 넣어야함
// // 동선 안내 데스크: POST /api/routes
// package com.app.yeoback_backend.controller.map;
//
// import com.app.yeoback_backend.dto.map.RouteRequestDTO;
// import com.app.yeoback_backend.dto.map.RouteResultDTO;
// import com.app.yeoback_backend.service.map.RouteService;
// import lombok.RequiredArgsConstructor;                         // final 필드를 채우는 생성자 자동 생성
// import org.springframework.http.ResponseEntity;                // 응답 상자
// import org.springframework.web.bind.annotation.PostMapping;    // POST 요청 연결
// import org.springframework.web.bind.annotation.RequestBody;    // JSON → record
// import org.springframework.web.bind.annotation.RequestMapping; // 공통 주소
// import org.springframework.web.bind.annotation.RestController; // 결과를 JSON 으로 응답
//
// @RestController
// @RequestMapping("/api/routes")
// @RequiredArgsConstructor
// public class RouteApiController {
//     private final RouteService routeService;
//
//     @PostMapping
//     public ResponseEntity<RouteResultDTO> route(@RequestBody RouteRequestDTO request) {
//         return ResponseEntity.ok(routeService.getRoute(request));
//     }
// }
