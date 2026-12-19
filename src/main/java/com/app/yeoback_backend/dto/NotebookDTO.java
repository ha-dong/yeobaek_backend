package com.app.yeoback_backend.dto;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;

/**
 * 수첩 목록 한 칸 (Mobile 20 나의 수첩) — 수첩에 저장된 여행 + 기록 개수
 */
@Getter @Setter @ToString
@NoArgsConstructor
public class NotebookDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private TripDTO trip;
    private int dayCount;        // 날짜별 기록 수 (수첩 칸 수)
    private int sentenceCount;   // 한 문장을 남긴 날 수
    private int photoCount;      // 그날의 기억 사진 수
}
