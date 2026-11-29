// [지도] //추가 카카오api 넣어야함
// 장소 안내 데스크
//   POST /api/places          장소 저장 → 번호(id) 포함해서 응답
//   GET  /api/places?ids=1,2  저장된 장소의 좌표 조회 (지도에 핀 찍기)
package com.app.yeoback_backend.controller.map;

import com.app.yeoback_backend.dto.map.PlaceDTO;
import com.app.yeoback_backend.service.PlaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;                // 상태코드 + 내용물을 담는 응답 상자
import org.springframework.web.bind.annotation.GetMapping;     // GET(조회) 요청 연결
import org.springframework.web.bind.annotation.PostMapping;    // POST(저장) 요청 연결
import org.springframework.web.bind.annotation.RequestBody;    // JSON → DTO
import org.springframework.web.bind.annotation.RequestMapping; // 공통 주소
import org.springframework.web.bind.annotation.RequestParam;   // 주소 ? 뒤의 값 꺼내기
import org.springframework.web.bind.annotation.RestController; // 결과를 JSON 으로 응답

import java.util.List;

@RestController
@RequestMapping("/api/places")
@RequiredArgsConstructor
public class PlaceApiController {
    private final PlaceService placeService;

    @PostMapping
    public ResponseEntity<PlaceDTO> save(@RequestBody PlaceDTO placeDTO) {
        return ResponseEntity.ok(placeService.save(placeDTO));
    }

    @GetMapping
    public ResponseEntity<List<PlaceDTO>> places(@RequestParam("ids") List<Long> ids) {
        return ResponseEntity.ok(placeService.getPlaces(ids));
    }
}
