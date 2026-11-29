package com.app.yeoback_backend.dto;

import com.app.yeoback_backend.domain.TogetherVO;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List; // 사진 번호 여러 개를 담는 상자

@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */ @Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */ @ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@EqualsAndHashCode(of = "id") /* 해석: 같은지 비교, 기능: Lombok 이 equals()·hashCode() 를 만들어 줌 (of = 비교할 칸) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class TogetherDTO implements Serializable {
    @Serial /* 해석: 직렬화용, 기능: serialVersionUID 같은 직렬화 칸이 맞는지 컴파일러가 검사하게 함 */
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long placeId;
    private String placeName;
    private String togetherTitle; // 게시글 제목
    private String togetherContent;// 모임 상세 내용
    private String togetherPurpose; // (식당) /(관광지)
    private String togetherArea; // (가까운 곳) / (먼 곳)
    private Integer togetherMaxMember;// 모임 최대 인원
    private LocalDateTime togetherStartDate;// 모임 시작하는 날짜
    private LocalDateTime togetherEndDate;// 모임 마무리 되는 시간
    private String togetherStatus; // (모집 중) / (마감) / (완료)
    private LocalDateTime createdDatetime;// 모임 생성 날짜
    private LocalDateTime updatedDatetime;// 모임 고친 날짜
    private Long memberId;// 모임장ID
    private Integer memberCount; //지금 인원.
    private Long coverFileId;    //대표 사진 번호 상세 맨 위 사진
    private Boolean joined;      //보는 사람이 참여 중인지
    private List<Long> photoIds; //사진 번호 전부 상세 사진 줄

    public TogetherVO toTogetherVO() {
        return TogetherVO.builder()
                .id(id)
                .placeId(placeId)
                .placeName(placeName)
                .togetherTitle(togetherTitle)
                .togetherContent(togetherContent)
                .togetherPurpose(togetherPurpose)
                .togetherArea(togetherArea)
                .togetherMaxMember(togetherMaxMember)
                .togetherStartDate(togetherStartDate)
                .togetherEndDate(togetherEndDate)
                .togetherStatus(togetherStatus)
                .build();
    }
}