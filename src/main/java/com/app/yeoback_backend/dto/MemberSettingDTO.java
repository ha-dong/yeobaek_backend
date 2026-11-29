package com.app.yeoback_backend.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * tbl_member_setting 한 행 (id = 회원 id)
 * 수정할 때는 null 인 항목은 바꾸지 않는다 (MemberSettingMapper.update)
 */
@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */ @Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */ @ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class MemberSettingDTO {
    private Long id;
    private String themaColor;
    private Boolean aliasPublic;
    private Boolean phonePublic;
    private Boolean noteAutoSave;
}
