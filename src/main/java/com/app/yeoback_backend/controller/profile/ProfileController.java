package com.app.yeoback_backend.controller.profile;

import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.profile.ProfileResponseDTO;
import com.app.yeoback_backend.dto.profile.ProfileUpdateRequestDTO;
import com.app.yeoback_backend.dto.profile.SettingUpdateRequestDTO;
import com.app.yeoback_backend.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 내 프로필 API (/api/profile) — 모두 로그인 필요 (Authorization: Bearer)
 *  GET    /api/profile           프로필 + 세부 설정 조회
 *  PUT    /api/profile           닉네임 · 소개 수정
 *  PATCH  /api/profile/settings  취향 · 키워드 · 공개 설정 · 컬러 수정 (보낸 항목만)
 *  POST   /api/profile/avatar    프로필 사진 올리기 (multipart, 필드 이름 file)
 *  DELETE /api/profile/avatar    프로필 사진 지우기
 * 모든 응답은 수정 후의 프로필 전체(ProfileResponseDTO)
 */
@RestController /* 해석: REST 컨트롤러(안내 데스크), 기능: @Controller+@ResponseBody → 메서드가 돌려준 값을 JSON 으로 화면에 보냄 */
@RequestMapping("/api/profile") /* 해석: 요청 주소 연결, 기능: 이 클래스의 모든 주소 앞에 공통으로 붙는 주소 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class ProfileController {
    private final ProfileService profileService;

    @GetMapping /* 해석: GET 주소 연결, 기능: GET(보기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<ProfileResponseDTO> getProfile(@AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails user) {
        return ResponseEntity.ok(profileService.getProfile(user.getId()));
    }

    @PutMapping /* 해석: PUT 주소 연결, 기능: PUT(통째로 고치기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<ProfileResponseDTO> updateProfile(@AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails user,
                                                            @RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ ProfileUpdateRequestDTO request) {
        return ResponseEntity.ok(profileService.updateProfile(user.getId(), request));
    }

    @PatchMapping("/settings") /* 해석: PATCH 주소 연결, 기능: PATCH(한 칸만 고치기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<ProfileResponseDTO> updateSettings(@AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails user,
                                                             @RequestBody /* 해석: 요청 본문, 기능: 화면이 보낸 JSON 을 이 객체의 칸에 채워 넣음 */ SettingUpdateRequestDTO request) {
        return ResponseEntity.ok(profileService.updateSettings(user.getId(), request));
    }

    @PostMapping("/avatar") /* 해석: POST 주소 연결, 기능: POST(만들기·무언가 하기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<ProfileResponseDTO> uploadAvatar(@AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails user,
                                                           @RequestParam("file") /* 해석: 요청 파라미터, 기능: ?이름=값 또는 폼(파일) 칸의 값을 꺼내 넣음 */ MultipartFile file) {
        return ResponseEntity.ok(profileService.uploadAvatar(user.getId(), file));
    }

    @DeleteMapping("/avatar") /* 해석: DELETE 주소 연결, 기능: DELETE(지우기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<ProfileResponseDTO> deleteAvatar(@AuthenticationPrincipal /* 해석: 인증된 주인공, 기능: 토큰으로 확인한 지금 로그인한 사용자 정보를 넣음 */ CustomUserDetails user) {
        return ResponseEntity.ok(profileService.deleteAvatar(user.getId()));
    }
}
