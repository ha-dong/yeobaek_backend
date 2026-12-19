package com.app.yeoback_backend.controller.post;

import com.app.yeoback_backend.aop.annotation.LogStatus;
import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.PostCommentDTO;
import com.app.yeoback_backend.dto.PostReportDTO;
import com.app.yeoback_backend.service.PostReactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 자유게시판 좋아요 · 댓글 · 신고 API */
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostReactionAPIController {
    private final PostReactionService reactionService;

    // 좋아요 → { liked, likeCount }
    @PutMapping("/{postId}/like")
    @LogStatus
    public ResponseEntity<?> like(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long postId) {
        return ResponseEntity.ok(reactionService.setLike(postId, user.getId(), true));
    }

    // 좋아요 취소 → { liked, likeCount }
    @DeleteMapping("/{postId}/like")
    @LogStatus
    public ResponseEntity<?> unlike(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long postId) {
        return ResponseEntity.ok(reactionService.setLike(postId, user.getId(), false));
    }

    // 댓글 목록 (오래된 순). after: 앞 응답의 nextAfter
    @GetMapping("/{postId}/comments")
    @LogStatus
    public ResponseEntity<?> comments(@PathVariable Long postId, @RequestParam(required = false) Long after) {
        return ResponseEntity.ok(reactionService.getComments(postId, after));
    }

    // 댓글 쓰기 { commentContent }
    @PostMapping("/{postId}/comments")
    @LogStatus
    public ResponseEntity<?> writeComment(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long postId,
                                          @RequestBody PostCommentDTO request) {
        return ResponseEntity.ok(Map.of("comment", reactionService.writeComment(postId, user.getId(), request)));
    }

    // 댓글 고치기 (쓴 사람만) { commentContent }
    @PutMapping("/comments/{commentId}")
    @LogStatus
    public ResponseEntity<?> updateComment(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long commentId,
                                           @RequestBody PostCommentDTO request) {
        return ResponseEntity.ok(Map.of("comment", reactionService.updateComment(commentId, user.getId(), request)));
    }

    // 댓글 지우기 (쓴 사람만)
    @DeleteMapping("/comments/{commentId}")
    @LogStatus
    public ResponseEntity<?> deleteComment(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long commentId) {
        reactionService.deleteComment(commentId, user.getId());
        return ResponseEntity.ok(Map.of("message", "댓글을 지웠어요."));
    }

    // 글 신고 { reportReason, reportContent }
    @PostMapping("/{postId}/reports")
    @LogStatus
    public ResponseEntity<?> reportPost(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long postId,
                                        @RequestBody PostReportDTO request) {
        reactionService.reportPost(postId, user.getId(), request);
        return ResponseEntity.ok(Map.of("message", "신고를 접수했어요."));
    }

    // 댓글 신고 { reportReason, reportContent }
    @PostMapping("/comments/{commentId}/reports")
    @LogStatus
    public ResponseEntity<?> reportComment(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long commentId,
                                           @RequestBody PostReportDTO request) {
        reactionService.reportComment(commentId, user.getId(), request);
        return ResponseEntity.ok(Map.of("message", "신고를 접수했어요."));
    }
}
