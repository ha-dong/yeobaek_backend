package com.app.yeoback_backend.controller.together;

import com.app.yeoback_backend.aop.annotation.LogStatus;
import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.TogetherDTO;
import com.app.yeoback_backend.dto.TogetherMemberDTO; // 참여자 한 명을 담는 양식
import com.app.yeoback_backend.service.TogetherMemberService; // 참여자 목록(닉네임)을 찾아 주는 직원
import com.app.yeoback_backend.service.TogetherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType; // "이 주소는 파일(multipart)을 받아요" 표시
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile; // 화면에서 올린 사진 파일

import java.util.List; // 여러 개 묶음 (모임 목록 · 참여자 목록)
import java.util.Map;

@RestController /* 해석: REST 컨트롤러(안내 데스크), 기능: @Controller+@ResponseBody → 메서드가 돌려준 값을 JSON 으로 화면에 보냄 */
@RequestMapping("/api/together") /* 해석: 요청 주소 연결, 기능: 이 클래스의 모든 주소 앞에 공통으로 붙는 주소 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class TogetherApiController {
    private final TogetherService togetherService;
    private final TogetherMemberService togetherMemberService; // @RequiredArgsConstructor 덕분에 Spring 이 알아서 넣어 줌

    // 모임장이 모임방 생성
    @PostMapping("/write") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    @LogStatus /* 해석: 로그 상태(팀이 만든 이름표), 기능: LogAspect 가 실행 전 ▶ · 후 ◀ 를 서버 로그에 남김 */
    public ResponseEntity<?> write(@RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ TogetherDTO togetherDTO,
                                  @AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails userDetails) {//@AuthenticationPrincipal(현재 로드인이 된 사람)
        log.info("togetherDTO {}, memberId {}", togetherDTO, userDetails.getId()); // {} 가 하나라 회원 번호가 안 찍히던 것
        Long togetherId = togetherService.create(togetherDTO, userDetails.getId()); // 새 모임 번호를 받아 둠
        // togetherId 도 돌려줌 (주문하면 주문 번호를 주는 것처럼) → 화면이 만든 모임 상세로 이동
        return ResponseEntity.ok(Map.of("message", "모임이 생성 되었습니다.", "togetherId", togetherId));
    }

    // 모임 목록: GET /api/together (인연 화면). 없어서 404 가 나던 주소
    //   @GetMapping 에 주소가 없으면 클래스 주소(/api/together) 그대로
    @GetMapping /* 해석: GET 주소 연결, 기능: GET(보기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<List<TogetherDTO>> list(@AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails userDetails) { // 로그인한 사람을 받아 → 서비스가 카드마다 joined(참여 중) 계산
        return ResponseEntity.ok(togetherService.getList(userDetails.getId()));
    }

    // 모임 한 개 + 참여자: GET /api/together/3 (모임을 만든 뒤 열리는 상세 화면)
    //   @PathVariable: 주소의 {togetherId} 자리 숫자를 꺼냄. \\d+ = 숫자만 받겠다는 뜻
    @GetMapping("/{togetherId:\\d+}") /* 해석: GET 주소 연결, 기능: GET(보기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<?> detail(@PathVariable /* 해석: 주소 속 변수, 기능: 주소의 {이름} 자리 값을 꺼내 이 매개변수에 넣음 */ Long togetherId) {
        TogetherDTO together = togetherService.getDetail(togetherId); // 없는 모임이면 404 · getTogether → getDetail (사진 번호까지)
        List<TogetherMemberDTO> members = togetherMemberService.getMembers(togetherId); // 본명 없이 닉네임만
        return ResponseEntity.ok(Map.of("together", together, "members", members));
    }

    @PutMapping("/{togetherId:\\d+}") /* 해석: PUT 주소 연결, 기능: PUT(통째로 고치기) 요청이 이 주소로 오면 이 메서드 실행 */ // 모임 고치기 PUT /api/together/3 (모임장만) → 보내는 모양은 모임 만들기와 같음 · 고치기 화면은 후순위
    @LogStatus /* 해석: 로그 상태(팀이 만든 이름표), 기능: LogAspect 가 실행 전 ▶ · 후 ◀ 를 서버 로그에 남김 */
    public ResponseEntity<?> modify(@PathVariable /* 해석: 주소 속 변수, 기능: 주소의 {이름} 자리 값을 꺼내 이 매개변수에 넣음 */ Long togetherId,
                                    @RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ TogetherDTO togetherDTO,
                                    @AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails userDetails) {
        togetherDTO.setId(togetherId); // 몇 번 모임인지는 body 가 아니라 주소에서 꺼냄 (남의 모임 번호를 몰래 넣지 못하게)
        togetherService.modify(togetherDTO, userDetails.getId());
        return ResponseEntity.ok(Map.of("message", "모임을 고쳤어요.", "together", togetherService.getDetail(togetherId)));
    }

    @PatchMapping("/{togetherId:\\d+}/status") /* 해석: PATCH 주소 연결, 기능: PATCH(한 칸만 고치기) 요청이 이 주소로 오면 이 메서드 실행 */ // 모집 마감 · 다시 모집 · 끝내기 (모임장만) → 상세 화면 모임장 버튼이 부름. body: { "togetherStatus": "close" }
    @LogStatus /* 해석: 로그 상태(팀이 만든 이름표), 기능: LogAspect 가 실행 전 ▶ · 후 ◀ 를 서버 로그에 남김 */
    public ResponseEntity<?> changeStatus(@PathVariable /* 해석: 주소 속 변수, 기능: 주소의 {이름} 자리 값을 꺼내 이 매개변수에 넣음 */ Long togetherId,
                                          @RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ Map<String, String> body,
                                          @AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails userDetails) {
        String togetherStatus = body.get("togetherStatus"); // open / close / ended
        togetherService.changeStatus(togetherId, userDetails.getId(), togetherStatus);
        return ResponseEntity.ok(Map.of("message", "모임 상태를 바꿨어요.", "togetherStatus", togetherStatus));
    }

    @PostMapping(value = "/{togetherId:\\d+}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE) /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */ // 사진 올리기 (모임장만) → 모임 만들기 직후 화면이 부름. multipart = 파일 묶음으로 받음
    @LogStatus /* 해석: 로그 상태(팀이 만든 이름표), 기능: LogAspect 가 실행 전 ▶ · 후 ◀ 를 서버 로그에 남김 */
    public ResponseEntity<?> addPhotos(@PathVariable /* 해석: 주소 속 변수, 기능: 주소의 {이름} 자리 값을 꺼내 이 매개변수에 넣음 */ Long togetherId,
                                       @RequestParam("files") /* 해석: 요청 파라미터, 기능: ?이름=값 또는 폼(파일) 칸의 값을 꺼내 넣음 */ List<MultipartFile> files, // 화면 FormData 의 "files" 칸 → 여러 장이라 List
                                       @AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails userDetails) {
        List<Long> photoIds = togetherService.addPhotos(togetherId, userDetails.getId(), files);
        return ResponseEntity.ok(Map.of("message", "사진을 올렸어요.", "photoIds", photoIds));
    }
    //모임방 입장 (인원 +1)
    //   - 주소에 {togetherId} 자리가 없어서 @PathVariable 이 번호를 못 꺼내 500 이 났어요
    //   - GET = 보기만, POST = 무언가를 바꿈. 입장은 출석부에 한 줄 적는 일이라 POST
    @PostMapping("/{togetherId:\\d+}/join") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    @LogStatus /* 해석: 로그 상태(팀이 만든 이름표), 기능: LogAspect 가 실행 전 ▶ · 후 ◀ 를 서버 로그에 남김 */
    public ResponseEntity<?> join(@PathVariable /* 해석: 주소 속 변수, 기능: 주소의 {이름} 자리 값을 꺼내 이 매개변수에 넣음 */ Long togetherId,
                                  @AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails userDetails) {
        log.info("togetherId {}, memberId: {}", togetherId, userDetails.getId());

        //안내 데스크(컨트롤러)는 번호 두 개만 전달. 중복 · 정원 · 모집 상태 검사는 직원(서비스)이 함
        //   사용자 번호는 body 가 아니라 로그인 토큰에서 꺼냄 → 남의 번호로 대신 입장할 수 없음
        int memberCount = togetherService.join(togetherId, userDetails.getId());

        return ResponseEntity.ok(Map.of(
                "message", "모임방에 입장했습니다.",
                "togetherId", togetherId, // existDTO.getId() → togetherId (같은 값)
                "memberCount", memberCount // 늘어난 인원
                ));
    }

    // 모임방 나가기 (인원 -1)
    //   입장과 주소는 같고 방식만 DELETE = "내 참여 기록을 지워 주세요"
    @DeleteMapping("/{togetherId:\\d+}/join") /* 해석: DELETE 주소 연결, 기능: DELETE(지우기) 요청이 이 주소로 오면 이 메서드 실행 */
    @LogStatus /* 해석: 로그 상태(팀이 만든 이름표), 기능: LogAspect 가 실행 전 ▶ · 후 ◀ 를 서버 로그에 남김 */
    public ResponseEntity<?> leave(@PathVariable /* 해석: 주소 속 변수, 기능: 주소의 {이름} 자리 값을 꺼내 이 매개변수에 넣음 */ Long togetherId,
                                   @AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails userDetails) {
        log.info("leave togetherId {}, memberId: {}", togetherId, userDetails.getId());

        int memberCount = togetherService.leave(togetherId, userDetails.getId());

        return ResponseEntity.ok(Map.of(
                "message", "모임방에서 나왔습니다.",
                "togetherId", togetherId,
                "memberCount", memberCount // 줄어든 인원
                ));
    }
}