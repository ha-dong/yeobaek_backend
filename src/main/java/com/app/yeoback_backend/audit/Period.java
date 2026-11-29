package com.app.yeoback_backend.audit;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */
@ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@SuperBuilder /* 해석: 상속 빌더, 기능: 부모 클래스 칸까지 채우는 builder 를 만들어 줌 (부모도 @SuperBuilder 필요) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public abstract class Period {
    private String createdDatetime;
    private String updatedDatetime;
}
