package com.app.yeoback_backend.service.recommend;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** 추천 기능의 외부 호출(장소 검색 · LLM)이 같이 쓰는 RestClient. 늦으면 기다리지 않고 실패로 본다 */
final class RecommendHttp {
    private RecommendHttp() {}

    static RestClient restClient(String baseUrl, int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(readTimeoutMs);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }
}
