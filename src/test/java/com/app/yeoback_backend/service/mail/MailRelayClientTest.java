package com.app.yeoback_backend.service.mail;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class MailRelayClientTest {
    private static final String URL = "https://script.google.com/macros/s/test/exec";
    private static final String RESULT = "https://script.googleusercontent.com/macros/echo?user_content_key=a%2Bb&lib=c";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    private MailRelayClient client(String token) {
        return new MailRelayClient(URL, token, builder);
    }

    private void scriptReplies(String body, MediaType type) {
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.token").value("secret"))
                .andExpect(jsonPath("$.to").value("a@example.com"))
                .andExpect(jsonPath("$.title").value("회원가입"))
                .andExpect(jsonPath("$.code").value("AB12CD"))
                .andExpect(jsonPath("$.minutes").value(5))
                .andRespond(withStatus(HttpStatus.FOUND).location(URI.create(RESULT)));
        server.expect(requestTo(RESULT)).andExpect(method(HttpMethod.GET)).andRespond(withSuccess(body, type));
    }

    @Test
    void 결과_주소까지_따라가_성공을_확인한다() {
        scriptReplies("{\"ok\":true,\"error\":null}", MediaType.APPLICATION_JSON);
        client("secret").sendCode("a@example.com", "회원가입", "AB12CD", 5);
        server.verify();
    }

    @Test
    void 스크립트가_거절하면_실패하고_비밀값은_드러나지_않는다() {
        scriptReplies("{\"ok\":false,\"error\":\"unauthorized\"}", MediaType.APPLICATION_JSON);
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> client("secret").sendCode("a@example.com", "회원가입", "AB12CD", 5));
        assertTrue(e.getMessage().contains("unauthorized"));
        assertFalse(e.getMessage().contains("secret"));
    }

    @Test
    void 로그인_화면이_오면_실패로_본다() {
        scriptReplies("<html>Sign in</html>", MediaType.TEXT_HTML);
        assertThrows(IllegalStateException.class,
                () -> client("secret").sendCode("a@example.com", "회원가입", "AB12CD", 5));
    }

    @Test
    void 구글이_아닌_주소로는_따라가지_않는다() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.FOUND).location(URI.create("https://evil.example/")));
        assertThrows(IllegalStateException.class,
                () -> client("secret").sendCode("a@example.com", "회원가입", "AB12CD", 5));
        server.verify();
    }

    @Test
    void 주소가_없으면_꺼져_있고_토큰이_없으면_보내지_않는다() {
        assertFalse(new MailRelayClient("", "", builder).isEnabled());
        assertThrows(IllegalStateException.class,
                () -> client("").sendCode("a@example.com", "회원가입", "AB12CD", 5));
    }
}
