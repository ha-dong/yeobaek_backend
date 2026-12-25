package com.app.yeoback_backend.service.mail;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.Map;

/**
 * Google Apps Script(mail-relay/Code.gs)로 인증메일 발송을 부탁한다
 *  메일 포트(587)가 막힌 서버(Render 무료)에서 HTTPS 로 메일을 보내기 위한 길
 *  주소: mail.relay.url (환경 변수 MAIL_RELAY_URL). 비어 있으면 쓰지 않고 Gmail SMTP 로 보낸다
 *  비밀값: mail.relay.token (환경 변수 MAIL_RELAY_TOKEN, 스크립트 속성 MAIL_TOKEN 과 같은 값)
 */
@Component
public class MailRelayClient {
    private final RestClient http;
    private final String url;
    private final String token;

    @Autowired
    public MailRelayClient(@Value("${mail.relay.url:}") String url, @Value("${mail.relay.token:}") String token) {
        this(url, token, RestClient.builder().requestFactory(requestFactory()));
    }

    MailRelayClient(String url, String token, RestClient.Builder builder) {
        this.url = url == null ? "" : url.trim();
        this.token = token == null ? "" : token.trim();
        this.http = builder.build();
    }

    private static SimpleClientHttpRequestFactory requestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(20_000);
        return factory;
    }

    public boolean isEnabled() {
        return !url.isEmpty();
    }

    /** 보내지 못하면 IllegalStateException (주소와 비밀값은 메시지에 넣지 않는다) */
    public void sendCode(String email, String title, String code, long ttlMinutes) {
        if (token.isEmpty()) throw new IllegalStateException("MAIL_RELAY_TOKEN 이 비어 있음");

        ResponseEntity<String> response;
        try {
            response = http.post()
                    .uri(URI.create(url))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("token", token, "to", email, "title", title, "code", code, "minutes", ttlMinutes))
                    .retrieve()
                    .toEntity(String.class);

            // Apps Script 는 처리 결과를 googleusercontent.com 의 일회용 주소로 넘겨준다 → GET 으로 받아 온다
            URI result = response.getHeaders().getLocation();
            if (response.getStatusCode().is3xxRedirection() && isGoogleResult(result)) {
                response = http.get().uri(result).retrieve().toEntity(String.class);
            }
        } catch (Exception e) {
            throw new IllegalStateException("메일 스크립트에 연결하지 못함: " + e.getClass().getSimpleName());
        }

        String body = response.getBody() == null ? "" : response.getBody().replaceAll("\\s", "");
        if (body.startsWith("{") && body.contains("\"ok\":true")) return;
        // JSON 이 아니면 로그인 화면 등 → 웹 앱의 액세스 권한이 '모든 사용자'인지 확인
        throw new IllegalStateException("메일 스크립트가 거절함 (" + response.getStatusCode().value() + "): "
                + (body.startsWith("{") ? body : "JSON 아님 - 웹 앱 주소와 액세스 권한 확인"));
    }

    private static boolean isGoogleResult(URI uri) {
        return uri != null && "https".equals(uri.getScheme())
                && uri.getHost() != null && uri.getHost().endsWith(".googleusercontent.com");
    }
}
