package com.app.yeoback_backend.dto.auth;

import com.app.yeoback_backend.common.enumeration.CodePurpose;
import com.app.yeoback_backend.common.enumeration.ContactMethod;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** 인증코드 발송(/api/auth/code/send) · 확인(/api/auth/code/verify) 요청 */
@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */ @Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */ @NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */ @ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
public class CodeRequestDTO {
    private CodePurpose purpose;
    private ContactMethod method;
    private String contact;
    private String code;            // 확인할 때만 사용
}
