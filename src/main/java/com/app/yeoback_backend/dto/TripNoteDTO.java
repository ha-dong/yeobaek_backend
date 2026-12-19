package com.app.yeoback_backend.dto;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 수첩 하루 기록 (tbl_trip_note) — 여행이 끝나 수첩에 저장되면 날짜마다 한 줄
 *  - 화면: Mobile 21 Notebook (오늘의 한 문장 · 그날의 기억 · 방문 기록)
 */
@Getter @Setter @ToString
@EqualsAndHashCode(of = "id")
@NoArgsConstructor
public class TripNoteDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long tripId;            // 어느 여행인지 (tbl_trip_day.trip_id)
    private Long tripDayId;         // 어느 날인지
    private LocalDate tripDay;      // "2026-11-09"
    private Long memberId;          // 누구의 수첩인지
    private String noteTitle;       // 그날 제목 (없으면 "부산의 2일차")
    private String noteSentence;    // 오늘의 한 문장

    // 다녀온 일정 번호 (tbl_trip_note_visit)
    private List<Long> visitedScheduleIds = new ArrayList<>();
    // 그날의 기억 사진 번호 (tbl_file_note) → GET /api/notes/photos/{번호}
    private List<Long> photoIds = new ArrayList<>();
}
