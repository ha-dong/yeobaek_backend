package com.app.yeoback_backend.controller.recommend;

import com.app.yeoback_backend.aop.annotation.LogStatus;
import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.RecommendDTO;
import com.app.yeoback_backend.service.RecommendService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * 일정 빈 시간 AI 추천 (로그인한 회원, 내 여행만)
 *  POST /api/recommend/gap  { "scheduleId": 12 }
 *   → 12번 일정과 같은 날 다음 일정 사이에 들를 곳 최대 3곳
 *     { scheduleId, nextScheduleId, gapStart, gapEnd, provider, aiUsed, message, picks: [{ place, kind, reason, stayMinutes, suggestedStartTime, ... }] }
 *  오류 reason: no_next (다음 일정 없음) · no_place (앞뒤 일정에 장소 없음) · daily_limit (429) · forbidden · not_found
 */
@RestController
@RequestMapping("/api/recommend")
@RequiredArgsConstructor
public class RecommendAPIController {
    private final RecommendService recommendService;

    public record GapRequest(Long scheduleId) {}

    @PostMapping("/gap")
    @LogStatus
    public ResponseEntity<RecommendDTO> gap(@AuthenticationPrincipal CustomUserDetails user, @RequestBody GapRequest request) {
        return ResponseEntity.ok(recommendService.recommend(request.scheduleId(), user.getId()));
    }
}
