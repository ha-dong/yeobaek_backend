package com.app.yeoback_backend.controller.trip;

import com.app.yeoback_backend.aop.annotation.LogStatus;
import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.service.TripShareService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 동행 초대 · 함께하는 여행 API (초대받은 회원이 쓴다) */
@RestController
@RequestMapping("/api/trip")
@RequiredArgsConstructor
public class TripShareAPIController {
    private final TripShareService tripShareService;

    // 받은 초대
    @GetMapping("/invites")
    @LogStatus
    public ResponseEntity<?> invites(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(Map.of("trips", tripShareService.getInvites(user.getId())));
    }

    // 초대 수락
    @PostMapping("/invites/{tripId}/accept")
    @LogStatus
    public ResponseEntity<?> accept(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long tripId) {
        tripShareService.accept(tripId, user.getId());
        return ResponseEntity.ok(Map.of("message", "동행 초대 수락"));
    }

    // 초대 거절
    @DeleteMapping("/invites/{tripId}")
    @LogStatus
    public ResponseEntity<?> reject(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long tripId) {
        tripShareService.reject(tripId, user.getId());
        return ResponseEntity.ok(Map.of("message", "동행 초대 거절"));
    }

    // 함께하는 여행 목록
    @GetMapping("/shared")
    @LogStatus
    public ResponseEntity<?> shared(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(Map.of("trips", tripShareService.getSharedTrips(user.getId())));
    }

    // 함께하는 여행의 일정 (보기 전용)
    @GetMapping("/shared/{tripId}")
    @LogStatus
    public ResponseEntity<?> sharedDetail(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long tripId) {
        return ResponseEntity.ok(Map.of("trip", tripShareService.getSharedTrip(tripId, user.getId())));
    }

    // 함께하는 여행에서 나가기
    @DeleteMapping("/shared/{tripId}")
    @LogStatus
    public ResponseEntity<?> leave(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long tripId) {
        tripShareService.leave(tripId, user.getId());
        return ResponseEntity.ok(Map.of("message", "함께하는 여행에서 나가기"));
    }
}
