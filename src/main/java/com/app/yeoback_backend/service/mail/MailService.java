package com.app.yeoback_backend.service.mail;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * 이메일 인증코드 발송
 *  - Gmail SMTP (spring.mail.*) 사용, 발신 주소는 spring.mail.username
 *    코드 생성·비교는 VerificationService 가 서버에서 하고, 여기서는 발송만 한다.
 */
@Service /* 해석: 서비스(업무 직원), 기능: 이 클래스를 업무 담당 Bean 으로 등록 → 다른 곳에 주입됨 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
@Slf4j /* 해석: 로그 도구, 기능: Lombok 이 log 변수를 만들어 log.info(...) 를 쓸 수 있게 함 */
public class MailService {

    private final JavaMailSender javaMailSender;

    @Value("${spring.mail.username:}") /* 해석: 설정 값 주입, 기능: application 설정의 ${이름} 값을 넣음 (: 뒤는 기본값) */
    private String senderEmail;

    public void sendCode(String email, String title, String code, long ttlMinutes) {
        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, false, "UTF-8");

            // 발신 주소는 기존 메일 계정 설정을 그대로 사용한다.
            if (senderEmail != null && !senderEmail.isBlank()) {
                helper.setFrom(senderEmail);
            }
            helper.setTo(email);
            helper.setSubject("[여백] " + title + " 인증코드");
            helper.setText("[여백] " + title + " 인증코드는 [" + code + "] 입니다.\n"
                    + ttlMinutes + "분 안에 입력해 주세요.", false);

            javaMailSender.send(mimeMessage);
            log.info("verification mail sent");
        } catch (Exception e) {
            throw new IllegalStateException("메일 발송 실패: " + e.getMessage(), e);
        }
    }
}
