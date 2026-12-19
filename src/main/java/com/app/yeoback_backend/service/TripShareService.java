package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.CompanionStatus;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.SharedTripDTO;
import com.app.yeoback_backend.dto.TripCompanionDTO;
import com.app.yeoback_backend.dto.TripDTO;
import com.app.yeoback_backend.dto.TripDayDTO;
import com.app.yeoback_backend.repository.ScheduleDAO;
import com.app.yeoback_backend.repository.TripCompanionDAO;
import com.app.yeoback_backend.repository.TripDAO;
import com.app.yeoback_backend.repository.TripDayDAO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 동행 초대와 일정 공유 (초대받은 회원 쪽)
 *  - 여행을 만든 회원이 동행에 여백 회원을 넣으면 pending 으로 저장된다 (TripService)
 *  - 초대는 서버에 여행이 만들어지면 바로 보인다 (일정을 아직 작성 중이어도)
 *  - 수락(done)해야 일정을 볼 수 있고, 보기만 된다. 고치는 API 는 여전히 만든 회원만 쓸 수 있다
 */
@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class TripShareService {
    private final TripDAO tripDAO;
    private final TripCompanionDAO tripCompanionDAO;
    private final TripDayDAO tripDayDAO;
    private final ScheduleDAO scheduleDAO;

    // 받은 초대 (아직 끝나지 않은 여행만)
    @Transactional(readOnly = true)
    public List<SharedTripDTO> getInvites(Long memberId) {
        return tripCompanionDAO.findShared(memberId, CompanionStatus.PENDING);
    }

    // 함께하는 여행 (수락한 여행)
    @Transactional(readOnly = true)
    public List<SharedTripDTO> getSharedTrips(Long memberId) {
        return tripCompanionDAO.findShared(memberId, CompanionStatus.DONE);
    }

    // 함께하는 여행의 일정 (보기 전용)
    @Transactional(readOnly = true)
    public TripDTO getSharedTrip(Long tripId, Long memberId) {
        boolean mine = getSharedTrips(memberId).stream().anyMatch(t -> t.getTripId().equals(tripId));
        TripDTO trip = mine ? tripDAO.findById(tripId).orElse(null) : null;
        if (trip == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "함께하는 여행을 찾을 수 없어요.");
        }
        List<TripCompanionDTO> companions = tripCompanionDAO.findAllByTripId(tripId).stream()
                .filter(c -> c.getCompanionStatus() != CompanionStatus.REJECT)
                .toList();
        // 연락처와 관계는 만든 회원만 보는 값
        companions.forEach(c -> {
            c.setCompanionContact(null);
            c.setCompanionRelation(null);
        });
        trip.setCompanions(companions);

        List<TripDayDTO> days = tripDayDAO.findAllByTripId(tripId);
        for (TripDayDTO day : days) {
            day.setSchedules(scheduleDAO.findAllByTripDayId(day.getId()));
        }
        trip.setDays(days);
        return trip;
    }

    // 초대 수락
    public void accept(Long tripId, Long memberId) {
        change(tripId, memberId, CompanionStatus.PENDING, CompanionStatus.DONE, "초대를 찾을 수 없어요. 취소되었을 수 있어요.");
    }

    // 초대 거절
    public void reject(Long tripId, Long memberId) {
        change(tripId, memberId, CompanionStatus.PENDING, CompanionStatus.REJECT, "초대를 찾을 수 없어요. 취소되었을 수 있어요.");
    }

    // 함께하는 여행에서 나가기 (만든 회원에게는 거절로 보인다)
    public void leave(Long tripId, Long memberId) {
        change(tripId, memberId, CompanionStatus.DONE, CompanionStatus.REJECT, "함께하는 여행을 찾을 수 없어요.");
    }

    private void change(Long tripId, Long memberId, CompanionStatus from, CompanionStatus to, String notFound) {
        // 만든 회원이 여행을 고칠 때 동행을 지우고 다시 넣으므로, 여행 줄을 잠가 수락 · 거절이 사라지지 않게 한다
        tripCompanionDAO.lockTrip(tripId);
        if (tripCompanionDAO.changeStatus(tripId, memberId, from, to) == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", notFound);
        }
    }
}
