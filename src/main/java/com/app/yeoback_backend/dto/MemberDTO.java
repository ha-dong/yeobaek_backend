package com.app.yeoback_backend.dto;

import com.app.yeoback_backend.common.enumeration.MemberRole;
import com.app.yeoback_backend.common.enumeration.Status;
import com.app.yeoback_backend.domain.MemberVO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;

@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */ @Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */ @ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@EqualsAndHashCode(of = "id") /* 해석: 같은지 비교, 기능: Lombok 이 equals()·hashCode() 를 만들어 줌 (of = 비교할 칸) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class MemberDTO implements Serializable {
    @Serial /* 해석: 직렬화용, 기능: serialVersionUID 같은 직렬화 칸이 맞는지 컴파일러가 검사하게 함 */
    private static final long serialVersionUID = 1L;

    private Long id;
    private String memberEmail;
    private String memberPhone;
    // 화면에서 받아서 수정만 가능, 넘기는건 불가능
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) /* 해석: JSON 칸 설정, 기능: WRITE_ONLY = 받을 때만 쓰고 응답 JSON 에는 내보내지 않음 */
    private String memberPassword;
    private String memberName;
    private String memberAlias;
    private String memberBio;
    private Status memberStatus;
    private boolean memberLoginVerified;

    //
    private MemberRole memberRole;

    // 프로필사진

    // 유저가 설정한 설정값


    // toVO
    public MemberVO toMemberVO() {
        return MemberVO.builder()
                .id(id)
                .memberEmail(memberEmail)
                .memberPhone(memberPhone)
                .memberPassword(memberPassword)
                .memberName(memberName)
                .memberAlias(memberAlias)
                .memberBio(memberBio)
                .memberStatus(memberStatus)
                .build();
    }
}
