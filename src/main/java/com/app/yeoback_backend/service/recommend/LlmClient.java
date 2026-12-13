package com.app.yeoback_backend.service.recommend;

import java.util.Map;
import java.util.Optional;

/**
 * LLM 한 곳 (지금은 Gemini). 다른 LLM 으로 바꿀 때는 이 인터페이스를 구현하는 클래스만 새로 만든다.
 */
public interface LlmClient {

    /** 키가 설정돼 있는지 (없으면 AI 없이 점수 상위 장소를 기본 문장으로 보여준다) */
    boolean available();

    /**
     * JSON 으로 답을 받는다.
     * @param system 지시문
     * @param user   이번 요청의 데이터
     * @param schema 답의 JSON Schema
     * @return 모델이 만든 JSON 문자열. 실패하면 비어 있는 Optional (예외를 밖으로 던지지 않는다)
     */
    Optional<String> generateJson(String system, String user, Map<String, Object> schema);
}
