package com.app.yeoback_backend.scheduler;

import com.app.yeoback_backend.service.TripNoteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 수첩 자동 저장: 매일 00:10 (한국 시간) 에 끝난 여행을 수첩에 담는다
 *  여행마다 따로 저장(트랜잭션) → 한 여행이 실패해도 나머지는 저장된다
 *  서버가 꺼져 있던 날의 여행은 회원이 수첩 목록을 열 때 TripNoteService.getNotebooks 가 채운다
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NoteScheduler {
    private final TripNoteService tripNoteService;

    @Scheduled(cron = "0 10 0 * * *", zone = "Asia/Seoul")
    public void saveEndedTrips() {
        for (Long tripId : tripNoteService.findDueTripIds()) {
            try {
                tripNoteService.autoSave(tripId);
            } catch (RuntimeException e) {
                log.warn("수첩 자동 저장 실패: trip={} ({})", tripId, e.getMessage());
            }
        }
    }
}
