package com.app.yeoback_backend.controller.post;

import com.app.yeoback_backend.aop.annotation.LogStatus;
import com.app.yeoback_backend.service.PostReactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 자유게시판 신고 처리 API — 관리자만 (SecurityConfig 의 /api/admin/**) */
@RestController
@RequestMapping("/api/admin/post-reports")
@RequiredArgsConstructor
public class PostReportAdminAPIController {
    private final PostReactionService reactionService;

    public record ReviewRequest(String action) {}

    // 신고 목록 (최신순). status: pending · done · reject, before: 앞 응답의 nextBefore
    @GetMapping
    @LogStatus
    public ResponseEntity<?> list(@RequestParam(defaultValue = "pending") String status,
                                  @RequestParam(required = false) Long before) {
        return ResponseEntity.ok(reactionService.getReports(status, before));
    }

    // 처리 { action } : hide(숨기기) · restore(되살리기). 같은 글 · 댓글에 들어온 신고가 함께 처리된다
    @PutMapping("/{reportId}")
    @LogStatus
    public ResponseEntity<?> review(@PathVariable Long reportId, @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(Map.of("report", reactionService.review(reportId, request.action())));
    }
}
