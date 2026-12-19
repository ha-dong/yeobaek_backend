package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.CompanionStatus;
import com.app.yeoback_backend.common.enumeration.DestinationType;
import com.app.yeoback_backend.common.enumeration.TripCategory;
import com.app.yeoback_backend.common.enumeration.TripStatus;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.DestinationDTO;
import com.app.yeoback_backend.dto.TripCompanionDTO;
import com.app.yeoback_backend.dto.TripDTO;
import com.app.yeoback_backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/** 여행 동행에 여백 회원 넣기 */
class TripCompanionTest {
    private static final long ME = 1L;
    private static final long FRIEND = 2L;

    private final TripDAO tripDAO = mock(TripDAO.class);
    private final TripCompanionDAO companionDAO = mock(TripCompanionDAO.class);
    private final TripDayDAO dayDAO = mock(TripDayDAO.class);
    private final DestinationDAO destinationDAO = mock(DestinationDAO.class);
    private final TripService service = new TripService(tripDAO, companionDAO, dayDAO, mock(ScheduleDAO.class),
            mock(PlaceDAO.class), destinationDAO, mock(TripNoteService.class));

    @BeforeEach
    void setUp() {
        DestinationDTO city = mock(DestinationDTO.class);
        when(city.isDomesticCity()).thenReturn(true);
        when(city.getDestinationType()).thenReturn(DestinationType.COUNTRY);
        when(destinationDAO.findById(any())).thenReturn(Optional.of(city));
        when(companionDAO.findActiveMemberAlias(FRIEND)).thenReturn(Optional.of("느린여행"));
    }

    @Test
    void 새_회원은_닉네임과_대기_상태로_저장한다() {
        TripCompanionDTO c = member(FRIEND);
        c.setCompanionName("아무 이름");
        c.setCompanionStatus(CompanionStatus.DONE); // 화면이 수락으로 보내도 믿지 않는다
        service.createTrip(trip(c), ME);

        verify(companionDAO).save(c);
        assertEquals("느린여행", c.getCompanionName());
        assertEquals(CompanionStatus.PENDING, c.getCompanionStatus());
    }

    @Test
    void 나와_중복_회원과_없는_회원은_막는다() {
        assertThrows(ApiException.class, () -> service.createTrip(trip(member(ME)), ME));
        assertThrows(ApiException.class, () -> service.createTrip(trip(member(FRIEND), member(FRIEND)), ME));
        assertThrows(ApiException.class, () -> service.createTrip(trip(member(99L)), ME));
    }

    @Test
    void 여행을_고쳐도_이미_있던_회원의_상태가_이어진다() {
        TripDTO before = trip();
        before.setId(10L);
        before.setMemberId(ME);
        before.setTripStatus(TripStatus.SAVE);
        when(tripDAO.findById(10L)).thenReturn(Optional.of(before));
        TripCompanionDTO old = member(FRIEND);
        old.setCompanionName("느린여행");
        old.setCompanionStatus(CompanionStatus.DONE);
        when(companionDAO.findAllByTripId(10L)).thenReturn(List.of(old));

        TripCompanionDTO sent = member(FRIEND);
        TripDTO after = trip(sent);
        after.setId(10L);
        service.updateTrip(after, ME);

        assertEquals(CompanionStatus.DONE, sent.getCompanionStatus());
        verify(companionDAO, never()).findActiveMemberAlias(anyLong()); // 탈퇴한 동행이 있어도 여행은 고칠 수 있다
    }

    @Test
    void 비회원은_이름만으로_저장한다() {
        TripCompanionDTO c = new TripCompanionDTO();
        c.setCompanionName("민준");
        service.createTrip(trip(c), ME);

        verify(companionDAO).save(c);
        assertEquals("민준", c.getCompanionName());
        assertNull(c.getCompanionStatus());
    }

    private static TripCompanionDTO member(long id) {
        TripCompanionDTO c = new TripCompanionDTO();
        c.setMemberId(id);
        return c;
    }

    private static TripDTO trip(TripCompanionDTO... companions) {
        TripDTO t = new TripDTO();
        t.setTripCategory(TripCategory.DOMESTIC);
        t.setDestinationId(1L);
        t.setDepartureId(2L);
        t.setTripStartDate(LocalDate.of(2026, 12, 24));
        t.setTripEndDate(LocalDate.of(2026, 12, 25));
        t.setCompanions(List.of(companions));
        return t;
    }
}
