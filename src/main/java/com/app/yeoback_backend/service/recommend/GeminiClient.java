package com.app.yeoback_backend.service.recommend;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Google AI Studio (Gemini API) generateContent
 *  POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent
 *  키: application.yaml gemini.api-key (헤더 x-goog-api-key) · 모델: gemini.model
 *
 * 답을 JSON 으로 받는 설정은 문서에 두 가지 모양이 있다.
 *  - 지금 REST 예시: generationConfig.responseFormat.text { mimeType: APPLICATION_JSON, schema }
 *  - 이전부터 쓰던 모양: generationConfig.responseMimeType + responseJsonSchema
 * 먼저 지금 모양으로 보내고, 400 이 오면 이전 모양으로 한 번 더 보낸다.
 */
@Slf4j
@Component
public class GeminiClient implements LlmClient {
    private final String apiKey;
    private final String model;
    private final RestClient http = RecommendHttp.restClient("https://generativelanguage.googleapis.com", 20_000);

    public GeminiClient(@Value("${gemini.api-key:}") String apiKey,
                        @Value("${gemini.model:gemini-3.1-flash-lite}") String model) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null || model.isBlank() ? "gemini-3.1-flash-lite" : model.trim();
    }

    @Override
    public boolean available() {
        return !apiKey.isEmpty();
    }

    @Override
    public Optional<String> generateJson(String system, String user, Map<String, Object> schema) {
        if (!available()) return Optional.empty();
        Map<String, Object> current = Map.of(
                "maxOutputTokens", 4096,
                "responseFormat", Map.of("text", Map.of("mimeType", "APPLICATION_JSON", "schema", schema)));
        Map<String, Object> legacy = Map.of(
                "maxOutputTokens", 4096,
                "responseMimeType", "application/json",
                "responseJsonSchema", schema);
        try {
            return call(system, user, current);
        } catch (HttpClientErrorException.BadRequest e) {
            log.info("gemini: responseFormat 거절 → responseMimeType 으로 다시 보냄 ({})", e.getStatusText());
            try {
                return call(system, user, legacy);
            } catch (Exception again) {
                log.warn("gemini failed: {}", again.getMessage());
                return Optional.empty();
            }
        } catch (Exception e) {
            log.warn("gemini failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<String> call(String system, String user, Map<String, Object> generationConfig) {
        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", system))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", user)))),
                "generationConfig", generationConfig);

        JsonNode res = http.post()
                .uri("/v1beta/models/{model}:generateContent", model)
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-goog-api-key", apiKey)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        if (res == null) return Optional.empty();

        JsonNode candidate = res.path("candidates").path(0);
        if (candidate.isMissingNode()) {
            log.warn("gemini: 답이 없음 (blockReason={})", res.path("promptFeedback").path("blockReason").asText("-"));
            return Optional.empty();
        }
        String finish = candidate.path("finishReason").asText("");
        if (!finish.isEmpty() && !finish.equals("STOP")) {
            log.warn("gemini: 끝난 이유 {}", finish);
            return Optional.empty();
        }
        StringBuilder text = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            if (part.path("thought").asBoolean(false)) continue; // 생각 요약은 답이 아니다
            text.append(part.path("text").asText(""));
        }
        String json = stripFence(text.toString().trim());
        return json.isEmpty() ? Optional.empty() : Optional.of(json);
    }

    /** ```json ... ``` 으로 감싸 오는 경우 벗겨 낸다 */
    private static String stripFence(String s) {
        if (!s.startsWith("```")) return s;
        int start = s.indexOf('\n');
        int end = s.lastIndexOf("```");
        return start < 0 || end <= start ? s : s.substring(start + 1, end).trim();
    }
}
