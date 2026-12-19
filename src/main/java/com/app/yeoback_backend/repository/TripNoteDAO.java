package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.dto.NotebookDTO;
import com.app.yeoback_backend.dto.TripNoteDTO;
import com.app.yeoback_backend.mapper.TripNoteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TripNoteDAO {
    private final TripNoteMapper tripNoteMapper;

    // 수첩 칸 만들기 (이미 있으면 건너뜀)
    public void saveIfAbsent(Long tripDayId, Long memberId, String noteTitle) {
        tripNoteMapper.insertIfAbsent(tripDayId, memberId, noteTitle);
    }
    // 한 칸 조회
    public Optional<TripNoteDTO> findById(Long id) {
        return tripNoteMapper.selectById(id);
    }
    // 여행의 내 수첩 칸 목록
    public List<TripNoteDTO> findAllByTripId(Long tripId, Long memberId) {
        return tripNoteMapper.selectAllByTripId(tripId, memberId);
    }
    // 오늘의 한 문장 수정
    public void updateSentence(Long id, String noteSentence) {
        tripNoteMapper.updateSentence(id, noteSentence);
    }
    // 수첩 목록용 개수
    public NotebookDTO findStats(Long tripId, Long memberId) {
        return tripNoteMapper.selectStats(tripId, memberId);
    }

    // 여행 상태 save → finish
    public boolean finishTrip(Long tripId) {
        return tripNoteMapper.finishTrip(tripId) > 0;
    }
    // 자동 저장할 여행 번호
    public List<Long> findDueTripIds(LocalDate today) {
        return tripNoteMapper.selectDueTripIds(today);
    }

    // 방문 기록
    public List<Long> findVisitIds(Long noteId) {
        return tripNoteMapper.selectVisitIds(noteId);
    }
    public void replaceVisits(Long noteId, List<Long> scheduleIds) {
        tripNoteMapper.deleteVisits(noteId);
        if (!scheduleIds.isEmpty()) tripNoteMapper.insertVisits(noteId, scheduleIds);
    }
    public int countSchedulesInDay(Long tripDayId, List<Long> scheduleIds) {
        return scheduleIds.isEmpty() ? 0 : tripNoteMapper.countSchedulesInDay(tripDayId, scheduleIds);
    }

    // 그날의 기억 사진
    public void saveNoteFile(Long fileId, Long noteId) {
        tripNoteMapper.insertNoteFile(fileId, noteId);
    }
    public List<Long> findPhotoIds(Long noteId) {
        return tripNoteMapper.selectPhotoIds(noteId);
    }
    public int countPhotos(Long noteId) {
        return tripNoteMapper.countPhotos(noteId);
    }
    public Optional<Long> findNoteIdByFileId(Long fileId) {
        return tripNoteMapper.selectNoteIdByFileId(fileId);
    }
    public void deleteNoteFile(Long fileId) {
        tripNoteMapper.deleteNoteFile(fileId);
    }

    // 여행 삭제 때 정리
    public List<FileDTO> findFilesByTripId(Long tripId) {
        return tripNoteMapper.selectFilesByTripId(tripId);
    }
    public void deleteAllByTripId(Long tripId) {
        tripNoteMapper.deleteNoteFilesByTripId(tripId);
        tripNoteMapper.deleteAllByTripId(tripId);
    }
}
