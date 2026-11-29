// [지도] //추가 카카오api 넣어야함
// 장소 한 곳을 담는 서류 양식. 프론트 JSON 의 키 이름과 필드 이름이 같아요.
package com.app.yeoback_backend.dto.map;

import lombok.Getter;            // getter 자동 생성 (값 꺼내기)
import lombok.NoArgsConstructor; // 빈 생성자 자동 생성 (JSON 을 받을 빈 상자)
import lombok.Setter;            // setter 자동 생성 (값 넣기)

@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */ @Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */ @NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class PlaceDTO {
    private Long id;                // 우리 DB 번호 (tbl_place.id) → 모임의 place_id 로 들어감
    private String provider;        // 지도 회사: kakao / google
    private String providerPlaceId; // 그 회사가 붙인 장소 번호. 지도 빈 곳을 눌러 고르면 null
    private String name;            // 장소 이름
    private String address;         // 주소
    private Double lat;             // 위도 (남북)
    private Double lng;             // 경도 (동서)
}
