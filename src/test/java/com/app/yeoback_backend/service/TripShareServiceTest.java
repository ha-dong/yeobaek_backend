package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.CompanionStatus;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.SharedTripDTO;
import com.app.yeoback_backend.dto.TripCompanionDTO;
import com.app.yeoback_backend.dto.TripDTO;
import com.app.yeoback_backend.repository.*;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 동행 초대 · 함께하는 여행 */
class TripShareServiceTest {
    private static final long ME = 2L;
    private static final long TRIP = 10L;

    private final TripDAO tripDAO = mock(TripDAO.class);
    private final TripCompanionDAO companionDAO = mock(TripCompanionDAO.class);
    private final TripShareService service = new TripShareService(tripDAO, companionDAO, mock(TripDayDAO.class), mock(ScheduleDAO.class));

    @Test
    void 수락하지_않은_여행은_볼_수_없다() {
        when(tripDAO.findById(TRIP)).thenReturn(Optional.of(new TripDTO()));
        when(companionDAO.findShared(ME, CompanionStatus.DONE)).thenReturn(List.of());
        assertThrows(ApiException.class, () -> service.getSharedTrip(TRIP, ME));
        verify(tripDAO, never()).findById(TRIP);
    }

    @Test
    void 수락한_여행은_연락처와_관계와_거절한_사람을_빼고_보여준다() {
        SharedTripDTO shared = new SharedTripDTO();
        shared.setTripId(TRIP);
        when(companionDAO.findShared(ME, CompanionStatus.DONE)).thenReturn(List.of(shared));
        when(tripDAO.findById(TRIP)).thenReturn(Optional.of(new TripDTO()));
        TripCompanionDTO a = companion(ME, CompanionStatus.DONE);
        TripCompanionDTO b = companion(3L, CompanionStatus.REJECT);
        when(companionDAO.findAllByTripId(TRIP)).thenReturn(List.of(a, b));

        List<TripCompanionDTO> result = service.getSharedTrip(TRIP, ME).getCompanions();
        assertEquals(List.of(a), result);
        assertNull(a.getCompanionContact());
        assertNull(a.getCompanionRelation());
    }

    @Test
    void 수락은_여행을_잠근_뒤_대기_상태에서만_된다() {
        when(companionDAO.changeStatus(TRIP, ME, CompanionStatus.PENDING, CompanionStatus.DONE)).thenReturn(1, 0);
        service.accept(TRIP, ME);
        InOrder order = inOrder(companionDAO);
        order.verify(companionDAO).lockTrip(TRIP);
        order.verify(companionDAO).changeStatus(TRIP, ME, CompanionStatus.PENDING, CompanionStatus.DONE);

        assertThrows(ApiException.class, () -> service.accept(TRIP, ME)); // 취소됐거나 이미 처리한 초대
        assertThrows(ApiException.class, () -> service.leave(TRIP, ME));  // 함께하지 않는 여행
    }

    private static TripCompanionDTO companion(long memberId, CompanionStatus status) {
        TripCompanionDTO c = new TripCompanionDTO();
        c.setId(memberId);
        c.setMemberId(memberId);
        c.setCompanionContact("010");
        c.setCompanionRelation("친구");
        c.setCompanionStatus(status);
        return c;
    }
}
