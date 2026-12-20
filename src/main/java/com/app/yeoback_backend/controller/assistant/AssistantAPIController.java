package com.app.yeoback_backend.controller.assistant;

import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.AssistantDTO.Answer;
import com.app.yeoback_backend.dto.AssistantDTO.AskRequest;
import com.app.yeoback_backend.service.AssistantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * 여백 도우미(인연 화면 챗봇) — 로그인한 회원
 *  POST /api/assistant  { question, tripId?, history: [{ role: user|assistant, text }] }
 *   → { aiUsed, text, trips: [...], gatherings: [{ togetherId, title }], notes: [{ tripId, title }], posts: [{ postId, title }], links: [...] }
 *     aiUsed=false: AI 서버를 쓸 수 없음 (화면이 정해진 답을 보여 준다) / trips 가 있으면 여행을 골라 달라는 질문
 *  오류 reason: invalid · trip_not_found · daily_limit (429)
 */
@RestController
@RequestMapping("/api/assistant")
@RequiredArgsConstructor
public class AssistantAPIController {
    private final AssistantService assistantService;

    // @LogStatus 는 요청 내용을 로그에 남기므로 붙이지 않는다 (회원의 대화)
    @PostMapping
    public ResponseEntity<Answer> ask(@AuthenticationPrincipal CustomUserDetails user, @RequestBody AskRequest request) {
        return ResponseEntity.ok(assistantService.ask(user.getId(), request));
    }
}
