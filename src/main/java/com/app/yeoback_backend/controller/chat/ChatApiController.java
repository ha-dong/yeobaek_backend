// [채팅] 모임 대화 주소 안내 데스크
//   GET  /api/together/{모임번호}/chat/messages?after=0   메시지 읽기 (들어온 시각 이후만)
//   POST /api/together/{모임번호}/chat/messages           메시지 보내기  body: { "message": "안녕하세요" }
//   PATCH /api/together/{모임번호}/chat/messages/{메시지번호}  메세지 수정  body: { "message": "수정 내용" }
//   POST /api/together/{모임번호}/chat/photos             채팅 사진 추가: 사진 보내기  FormData: file
//   GET  /api/together/{모임번호}/chat/photos/{사진번호}    채팅 사진 추가: 사진 보기 (참여자만)
package com.app.yeoback_backend.controller.chat; // //수정 together → chat 폴더로 옮김 (채팅 컨트롤러를 한곳에 모음, ChatStompController 와 같은 곳)

import com.app.yeoback_backend.auth.CustomUserDetails; // 로그인한 사람 정보 (토큰에서 꺼냄)
import com.app.yeoback_backend.dto.ChatMessageDTO; // 메시지 한 개 양식
import com.app.yeoback_backend.dto.FileDTO; // 채팅 사진 추가
import com.app.yeoback_backend.service.ChatService; // 채팅 규칙 담당 직원
import com.app.yeoback_backend.service.FileStorageService; // 채팅 사진 추가: 사진 파일 위치 · 종류
import lombok.RequiredArgsConstructor; // final 칸을 채우는 생성자 자동 생성
import org.springframework.core.io.FileSystemResource; // 채팅 사진 추가
import org.springframework.core.io.Resource; // 채팅 사진 추가
import org.springframework.http.CacheControl; // 채팅 사진 추가
import org.springframework.http.MediaType; // 채팅 사진 추가
import org.springframework.http.ResponseEntity; // 상태코드 + 내용을 함께 돌려주는 상자
import org.springframework.security.core.annotation.AuthenticationPrincipal; // 지금 로그인한 사람을 파라미터로 받기
import org.springframework.web.bind.annotation.*; // @GetMapping, @PostMapping 등 주소 표시들
import org.springframework.web.multipart.MultipartFile; // 채팅 사진 추가

import java.nio.file.Files; // 채팅 사진 추가
import java.nio.file.Path; // 채팅 사진 추가
import java.util.List; // 여러 개 묶음
import java.util.Map; // { "이름": 값 } 모양의 묶음 (JSON 과 같은 모양)
import java.util.concurrent.TimeUnit; // 채팅 사진 추가

@RestController // 화면(React)에 JSON 으로 답하는 안내 데스크
@RequestMapping("/api/together/{togetherId:\\d+}/chat") // 이 클래스의 모든 주소 앞에 붙는 부분 (\\d+ = 숫자만)
@RequiredArgsConstructor // ChatService 를 Spring 이 넣어 줌
public class ChatApiController { // 클래스 시작
    private final ChatService chatService; // 채팅 규칙 담당 직원
    private final FileStorageService fileStorageService; // 채팅 사진 추가

    @GetMapping("/messages") // GET = 보기만 함
    public ResponseEntity<List<ChatMessageDTO>> messages(@PathVariable Long togetherId, // 주소의 모임 번호
                                                         @RequestParam(defaultValue = "0") Long after, // ?after=번호 (없으면 0)
                                                         @AuthenticationPrincipal CustomUserDetails userDetails) { // 로그인한 사람
        return ResponseEntity.ok(chatService.getMessages(togetherId, userDetails.getId(), after)); // 200 + 메시지 목록
    } // 메서드 끝

    @PostMapping("/messages") // POST = 새로 만듦 (메시지 한 줄 저장) · //수정 평소엔 웹소켓(ChatStompController)으로 보내고, 이 주소는 연결이 끊겼을 때 대신 쓰는 길
    public ResponseEntity<ChatMessageDTO> send(@PathVariable Long togetherId, // 주소의 모임 번호
                                               @RequestBody Map<String, String> body, // { "message": "..." }
                                               @AuthenticationPrincipal CustomUserDetails userDetails) { // 로그인한 사람
        return ResponseEntity.ok(chatService.send(togetherId, userDetails.getId(), body.get("message"), null)); // 200 + 저장된 메시지 · //수정 tempId 자리 null (REST 는 응답으로 바로 받으므로 짝 맞출 필요 없음) → 다른 참여자에게도 웹소켓으로 배달됨
    } // 메서드 끝

    @PatchMapping("/messages/{messageId:\\d+}") // 메세지 수정 (내 메세지만)
    public ResponseEntity<ChatMessageDTO> edit(@PathVariable Long togetherId,
                                               @PathVariable Long messageId,
                                               @RequestBody Map<String, String> body, // { "message": "수정 내용" }
                                               @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(chatService.edit(togetherId, userDetails.getId(), messageId, body.get("message"))); // 200 + 수정된 메세지
    } // 메서드 끝

    @PostMapping(value = "/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE) // 채팅 사진 추가: 사진 한 장 보내기 (FormData "file")
    public ResponseEntity<ChatMessageDTO> sendPhoto(@PathVariable Long togetherId,
                                                    @RequestParam("file") MultipartFile file,
                                                    @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(chatService.sendPhoto(togetherId, userDetails.getId(), file)); // 200 + 저장된 사진 메세지 (다른 참여자에게는 웹소켓으로)
    }

    @GetMapping("/photos/{fileId:\\d+}") // 채팅 사진 추가: 사진 보기 (참여자만) → <img src> 는 쿠키의 로그인 토큰으로 확인됨
    public ResponseEntity<Resource> photo(@PathVariable Long togetherId,
                                          @PathVariable Long fileId,
                                          @AuthenticationPrincipal CustomUserDetails userDetails) {
        FileDTO file = chatService.getPhoto(togetherId, userDetails.getId(), fileId); // 볼 수 없으면 403 · 404
        Path path = fileStorageService.pathOf(file);
        if (!Files.isReadable(path)) return ResponseEntity.notFound().build(); // 폴더에 파일이 없으면 404
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentTypeOf(file)))
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePrivate()) // 내 브라우저에만 저장 (공용 캐시 X)
                .body(new FileSystemResource(path));
    }
} // 클래스 끝
