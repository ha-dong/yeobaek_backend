package com.app.yeoback_backend.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;

/** 다른 회원이 나를 동행으로 넣은 여행 한 줄 (받은 초대 · 함께하는 여행 목록, 응답 전용) */
@Getter @Setter @ToString
@NoArgsConstructor
public class SharedTripDTO {
    private Long tripId;
    private String tripTitle;
    private Long destinationId;
    private LocalDate tripStartDate;
    private LocalDate tripEndDate;
    private Long ownerId;           // 여행을 만든 회원
    private String ownerAlias;
    private String ownerAvatarUrl;  // /api/files/{id}, 없으면 null
    private int peopleCount;        // 만든 사람 + 동행 (거절한 사람 제외)
}
