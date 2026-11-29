package com.app.yeoback_backend.dto.profile;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** PUT /api/profile 요청 — 프로필 수정 화면(닉네임 · 소개) */
@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */ @Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */ @ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class ProfileUpdateRequestDTO {
    private String alias;   // 2~12자
    private String bio;     // 80자 이내, 비워도 됨
}
