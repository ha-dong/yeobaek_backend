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

@RestController /* 해석: REST 컨트롤러(안내 데스크), 기능: @Controller+@ResponseBody → 메서드가 돌려준 값을 JSON 으로 화면에 보냄 */
@RequestMapping("/api/places") /* 해석: 요청 주소 연결, 기능: 이 클래스의 모든 주소 앞에 공통으로 붙는 주소 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class PlaceApiController {
    private final PlaceService placeService;

    @PostMapping /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<PlaceDTO> save(@RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ PlaceDTO placeDTO) {
        return ResponseEntity.ok(placeService.save(placeDTO));
    }

    @GetMapping /* 해석: GET 주소 연결, 기능: GET(보기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<List<PlaceDTO>> places(@RequestParam("ids") /* 해석: 요청 파라미터, 기능: ?이름=값 또는 폼(파일) 칸의 값을 꺼내 넣음 */ List<Long> ids) {
        return ResponseEntity.ok(placeService.getPlaces(ids));
    }
}
