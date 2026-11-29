package com.app.yeoback_backend.dto;

import com.app.yeoback_backend.domain.TogetherMemberVO;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime; //


@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */ @Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */ @ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@EqualsAndHashCode(of = "id") /* 해석: 같은지 비교, 기능: Lombok 이 equals()·hashCode() 를 만들어 줌 (of = 비교할 칸) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class TogetherMemberDTO implements Serializable {
    @Serial /* 해석: 직렬화용, 기능: serialVersionUID 같은 직렬화 칸이 맞는지 컴파일러가 검사하게 함 */
    private static final long serialVersionUID = 1L;

    private Long id; // 참여 기록 번호
    private Long togetherId; //어느 모임인지
    private Long memberId; // 누가 들어왔는지
    private String togetherRole; //(모임장) / (참여자)
    private Integer togetherGuestMember; //데려오는 동행 수
    private LocalDateTime createdDatetime; // 들어온 시간
    private String memberAlias;
    public TogetherMemberVO toTogetherMemberVO() {
        return TogetherMemberVO.builder()
                .id(id)
                .togetherId(togetherId)
                .memberId(memberId)
                .togetherRole(togetherRole)
                .togetherGuestMember(togetherGuestMember)
                .build();
    }
}