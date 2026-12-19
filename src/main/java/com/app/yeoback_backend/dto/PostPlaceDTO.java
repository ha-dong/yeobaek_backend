package com.app.yeoback_backend.dto;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;

/** 자유게시판 "장소 추천" 글에 붙은 장소와 추천한 회원 수 (AI 추천 점수에 쓴다) */
@Getter @Setter @ToString
@EqualsAndHashCode(of = "id")
@NoArgsConstructor
public class PostPlaceDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;                // tbl_place 번호
    private String googlePlaceId;
    private String kakaoPlaceId;
    private String placeName;
    private String placeAddress;
    private Double placeLat;
    private Double placeLng;
    private String placeKind;       // 글쓴이들이 가장 많이 고른 종류
    private int recommendCount;     // 글쓴이 + 좋아요를 누른 회원 (같은 회원은 한 번만)
}
