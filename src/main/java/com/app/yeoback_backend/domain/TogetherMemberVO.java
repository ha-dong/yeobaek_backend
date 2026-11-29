package com.app.yeoback_backend.domain;

import com.app.yeoback_backend.audit.Period;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

// TogetherVO 와 같은 모양 (만든 시간은 부모 Period 에 있음)
@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */
@ToString(callSuper = true) /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@EqualsAndHashCode(of = "id", callSuper = false) /* 해석: 같은지 비교, 기능: Lombok 이 equals()·hashCode() 를 만들어 줌 (of = 비교할 칸) */
@SuperBuilder /* 해석: 상속 빌더, 기능: 부모 클래스 칸까지 채우는 builder 를 만들어 줌 (부모도 @SuperBuilder 필요) */
public class TogetherMemberVO extends Period {
    private Long id;
    private Long togetherId;
    private Long memberId;
    private String togetherRole; // (모임장) / (참여자)
    private Integer togetherGuestMember; // 데려오는 동행 수
}