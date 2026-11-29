package com.app.yeoback_backend.dto;

import com.app.yeoback_backend.common.enumeration.OAuthProvider;
import com.app.yeoback_backend.domain.OAuthVO;
import lombok.*;

@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */
@Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */
@ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@EqualsAndHashCode(of = "id") /* 해석: 같은지 비교, 기능: Lombok 이 equals()·hashCode() 를 만들어 줌 (of = 비교할 칸) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class OAuthDTO {
    private Long id;
    private String providerId;
    private OAuthProvider provider;
    private String profileURL;
    private Long memberId;
    private String createdDatetime;
    private String updatedDatetime;

    public OAuthVO toOAuthVO(){
        return OAuthVO.builder()
                .id(id)
                .providerId(providerId)
                .provider(provider)
                .profileURL(profileURL)
                .memberId(memberId)
                .createdDatetime(createdDatetime)
                .updatedDatetime(updatedDatetime)
                .build();
    }
}

