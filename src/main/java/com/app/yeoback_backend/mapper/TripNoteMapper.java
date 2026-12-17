package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.dto.NotebookDTO;
import com.app.yeoback_backend.dto.TripNoteDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Mapper
public interface TripNoteMapper {
    // 수첩 칸 만들기 (같은 날 · 같은 회원이면 건너뜀)
    void insertIfAbsent(@Param("tripDayId") Long tripDayId, @Param("memberId") Long memberId, @Param("noteTitle") String noteTitle);
    // 한 칸 조회
    Optional<TripNoteDTO> selectById(Long id);
    // 여행의 내 수첩 칸 목록 (날짜순)
    List<TripNoteDTO> selectAllByTripId(@Param("tripId") Long tripId, @Param("memberId") Long memberId);
    // 오늘의 한 문장 수정
    void updateSentence(@Param("id") Long id, @Param("noteSentence") String noteSentence);
    // 수첩 목록용 개수 (칸 · 한 문장 · 사진)
    NotebookDTO selectStats(@Param("tripId") Long tripId, @Param("memberId") Long memberId);

    // 여행 상태 save → finish (이미 finish 면 그대로)
    int finishTrip(Long tripId);
    // 수첩에 자동 저장할 여행 번호: 저장(save) 상태 · 끝난 날이 today 보다 앞 · 자동 저장 켠 회원
    List<Long> selectDueTripIds(@Param("today") LocalDate today);

    // 방문 기록
    List<Long> selectVisitIds(Long noteId);
    void deleteVisits(Long noteId);
    void insertVisits(@Param("noteId") Long noteId, @Param("scheduleIds") List<Long> scheduleIds);
    // 일정 번호들이 모두 그날의 일정인지 확인용
    int countSchedulesInDay(@Param("tripDayId") Long tripDayId, @Param("scheduleIds") List<Long> scheduleIds);

    // 그날의 기억 사진 (tbl_file_note)
    void insertNoteFile(@Param("fileId") Long fileId, @Param("noteId") Long noteId);
    List<Long> selectPhotoIds(Long noteId);
    int countPhotos(Long noteId);
    Optional<Long> selectNoteIdByFileId(Long fileId);
    void deleteNoteFile(Long fileId);

    // 여행 삭제 때 정리
    List<FileDTO> selectFilesByTripId(Long tripId);
    void deleteNoteFilesByTripId(Long tripId);
    void deleteAllByTripId(Long tripId);
}
