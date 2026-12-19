package com.app.yeoback_backend.controller.note;

import com.app.yeoback_backend.aop.annotation.LogStatus;
import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.dto.TripDTO;
import com.app.yeoback_backend.dto.TripNoteDTO;
import com.app.yeoback_backend.service.FileStorageService;
import com.app.yeoback_backend.service.TripNoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 수첩 (일정 쪽) API — 화면: Mobile 20 나의 수첩 · Mobile 21 Notebook
 *  모임 수첩은 따로 (tbl_together_note) 만들 예정이라 주소를 trips · days 로 나눴다
 */
@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class TripNoteAPIController {
    private final TripNoteService tripNoteService;
    private final FileStorageService fileStorageService;

    // 수첩 목록 (수첩에 저장된 여행 + 저장을 기다리는 여행)
    @GetMapping("/trips")
    @LogStatus
    public ResponseEntity<?> notebooks(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(tripNoteService.getNotebooks(user.getId()));
    }

    // 수첩 한 권 (여행 · 일차 · 일정 + 날짜별 기록)
    @GetMapping("/trips/{tripId}")
    @LogStatus
    public ResponseEntity<?> notebook(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long tripId) {
        return ResponseEntity.ok(tripNoteService.getTripNotebook(tripId, user.getId()));
    }

    // 수첩에 저장하기 (수동 저장)
    @PostMapping("/trips/{tripId}")
    @LogStatus
    public ResponseEntity<?> save(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long tripId) {
        TripDTO trip = tripNoteService.saveTrip(tripId, user.getId());
        return ResponseEntity.ok(Map.of("message", "수첩에 저장했어요.", "trip", trip));
    }

    // 오늘의 한 문장
    @PatchMapping("/days/{noteId}")
    @LogStatus
    public ResponseEntity<?> sentence(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long noteId,
                                      @RequestBody SentenceRequest request) {
        TripNoteDTO note = tripNoteService.updateSentence(noteId, user.getId(), request.noteSentence());
        return ResponseEntity.ok(Map.of("note", note));
    }

    // 방문 기록 (다녀온 일정 번호 목록을 통째로)
    @PutMapping("/days/{noteId}/visits")
    @LogStatus
    public ResponseEntity<?> visits(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long noteId,
                                    @RequestBody VisitsRequest request) {
        List<Long> ids = tripNoteService.saveVisits(noteId, user.getId(), request.scheduleIds());
        return ResponseEntity.ok(Map.of("visitedScheduleIds", ids));
    }

    // 그날의 기억: 사진 올리기 (form-data "photo")
    @PostMapping(value = "/days/{noteId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @LogStatus
    public ResponseEntity<?> addPhoto(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long noteId,
                                      @RequestParam("photo") MultipartFile photo) {
        Long fileId = tripNoteService.addPhoto(noteId, user.getId(), photo);
        return ResponseEntity.ok(Map.of("photoId", fileId));
    }

    // 그날의 기억: 사진 보기 (내 수첩 사진만. 쿠키 토큰으로 <img> 에서 바로 열림)
    @GetMapping("/photos/{fileId}")
    public ResponseEntity<Resource> photo(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long fileId) {
        FileDTO file = tripNoteService.getPhoto(fileId, user.getId());
        Path path = fileStorageService.pathOf(file);
        if (!Files.isReadable(path)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentTypeOf(file)))
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePrivate())
                .body(new FileSystemResource(path));
    }

    // 그날의 기억: 사진 지우기
    @DeleteMapping("/photos/{fileId}")
    @LogStatus
    public ResponseEntity<?> deletePhoto(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long fileId) {
        tripNoteService.deletePhoto(fileId, user.getId());
        return ResponseEntity.ok(Map.of("message", "사진을 지웠어요."));
    }

    public record SentenceRequest(String noteSentence) {}

    public record VisitsRequest(List<Long> scheduleIds) {}
}
