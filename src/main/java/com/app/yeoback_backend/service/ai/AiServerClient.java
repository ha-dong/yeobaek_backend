package com.app.yeoback_backend.service.ai;

import com.app.yeoback_backend.dto.AssistantDTO.AiRequest;
import com.app.yeoback_backend.dto.AssistantDTO.AiResponse;
import com.app.yeoback_backend.dto.RecommendAiDTO.GapRequest;
import com.app.yeoback_backend.dto.RecommendAiDTO.GapResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * 파이썬 AI 서버(yeoback_AI) 호출 — AI(Gemini)는 모두 파이썬이 부르고, Spring 은 이 클래스만 쓴다
 *  서버가 꺼져 있거나 AI 가 답하지 못하면 비어 있는 Optional (예외를 밖으로 던지지 않는다)
 *  주소: application.yaml 의 ai.base-url (없으면 http://127.0.0.1:8000)
 *  비밀값: ai.token (파이썬 .env 의 AI_TOKEN 과 같은 값, 안 쓰면 비워 둔다)
 */
@Slf4j
@Component
public class AiServerClient {
    private final RestClient http;
    private final String token;

    public AiServerClient(@Value("${ai.base-url:http://127.0.0.1:8000}") String baseUrl, @Value("${ai.token:}") String token) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2_000);
        factory.setReadTimeout(30_000);
        this.http = RestClient.builder().baseUrl(baseUrl.trim()).requestFactory(factory).build();
        this.token = token == null ? "" : token.trim();
    }

    /** 여백 도우미(챗봇) 답 */
    public Optional<AiResponse> askAssistant(AiRequest request) {
        return post("/api/ai/assistant", request, AiResponse.class);
    }

    /** 일정 빈 시간에 들를 곳 고르기 */
    public Optional<GapResponse> pickForGap(GapRequest request) {
        return post("/api/ai/recommend/gap", request, GapResponse.class);
    }

    private <T> Optional<T> post(String uri, Object request, Class<T> type) {
        try {
            return Optional.ofNullable(http.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> {
                        if (!token.isEmpty()) h.set("X-AI-Token", token);
                    })
                    .body(request)
                    .retrieve()
                    .body(type));
        } catch (Exception e) {
            log.warn("AI 서버를 쓰지 못함 {}: {}", uri, e.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
