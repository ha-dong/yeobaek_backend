package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.TripStatus;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.*;
import com.app.yeoback_backend.mapper.FileMapper;
import com.app.yeoback_backend.mapper.MemberSettingMapper;
import com.app.yeoback_backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class TripNoteServiceTest {
    static final Long ME = 7L;
    static final LocalDate TODAY = LocalDate.of(2026, 12, 13);

    TripNoteDAO tripNoteDAO = mock(TripNoteDAO.class);
    TripDAO tripDAO = mock(TripDAO.class);
    TripDayDAO tripDayDAO = mock(TripDayDAO.class);
    ScheduleDAO scheduleDAO = mock(ScheduleDAO.class);
    DestinationDAO destinationDAO = mock(DestinationDAO.class);
    MemberSettingMapper settingMapper = mock(MemberSettingMapper.class);
    FileMapper fileMapper = mock(FileMapper.class);
    FileStorageService storage = mock(FileStorageService.class);
    TripNoteService service;

    @BeforeEach
    void setUp() {
        service = new TripNoteService(tripNoteDAO, tripDAO, tripDayDAO, scheduleDAO, destinationDAO, settingMapper, fileMapper, storage);
        service.setClock(Clock.fixed(TODAY.atStartOfDay(ZoneId.of("Asia/Seoul")).toInstant(), ZoneId.of("Asia/Seoul")));
        DestinationDTO busan = new DestinationDTO();
        busan.setDestinationName("부산");
        when(destinationDAO.findById(any())).thenReturn(Optional.of(busan));
        when(tripDayDAO.findAllByTripId(1L)).thenReturn(List.of(day(11L, "해운대 바다", "2026-12-10"), day(12L, null, "2026-12-11")));
    }

    @Test
    void 끝난_여행을_저장하면_날짜마다_수첩_칸을_만들고_완료로_바꾼다() {
        TripDTO trip = trip(1L, ME, TripStatus.SAVE, "2026-12-11");
        when(tripDAO.findById(1L)).thenReturn(Optional.of(trip));

        TripDTO saved = service.saveTrip(1L, ME);

        assertThat(saved.getTripStatus()).isEqualTo(TripStatus.FINISH);
        verify(tripNoteDAO).saveIfAbsent(11L, ME, "해운대 바다");
        verify(tripNoteDAO).saveIfAbsent(12L, ME, "부산의 2일차");
        verify(tripNoteDAO).finishTrip(1L);
    }

    @Test
    void 아직_안_끝났거나_작성_중이거나_남의_여행이면_저장하지_않는다() {
        when(tripDAO.findById(1L)).thenReturn(Optional.of(trip(1L, ME, TripStatus.SAVE, "2026-12-13")));
        assertThatThrownBy(() -> service.saveTrip(1L, ME)).isInstanceOf(ApiException.class).hasMessageContaining("끝난 뒤");

        when(tripDAO.findById(2L)).thenReturn(Optional.of(trip(2L, ME, TripStatus.WRITE, "2026-12-01")));
        assertThatThrownBy(() -> service.saveTrip(2L, ME)).isInstanceOf(ApiException.class).hasMessageContaining("저장을 마친");

        when(tripDAO.findById(3L)).thenReturn(Optional.of(trip(3L, 99L, TripStatus.SAVE, "2026-12-01")));
        assertThatThrownBy(() -> service.saveTrip(3L, ME)).isInstanceOf(ApiException.class).hasMessageContaining("내 여행");

        verify(tripNoteDAO, never()).finishTrip(anyLong());
    }

    @Test
    void 이미_수첩에_저장된_여행은_다시_만들지_않는다() {
        when(tripDAO.findById(1L)).thenReturn(Optional.of(trip(1L, ME, TripStatus.FINISH, "2026-12-11")));

        assertThat(service.saveTrip(1L, ME).getTripStatus()).isEqualTo(TripStatus.FINISH);
        verify(tripNoteDAO, never()).saveIfAbsent(any(), any(), any());
    }

    @Test
    void 자동_저장을_켰으면_목록을_열_때_밀린_여행을_저장한다() {
        when(tripDAO.findAllByMemberId(ME)).thenReturn(List.of(
                trip(1L, ME, TripStatus.SAVE, "2026-12-11"),    // 끝남 → 자동 저장
                trip(2L, ME, TripStatus.SAVE, "2026-12-20"),    // 아직 여행 전
                trip(3L, ME, TripStatus.WRITE, "2026-11-01"))); // 작성 중
        when(settingMapper.selectByMemberId(ME)).thenReturn(Optional.empty()); // 설정 없음 = 켬
        NotebookDTO stats = new NotebookDTO();
        stats.setDayCount(2);
        when(tripNoteDAO.findStats(1L, ME)).thenReturn(stats);

        TripNoteService.NotebookList list = service.getNotebooks(ME);

        assertThat(list.notebooks()).hasSize(1);
        assertThat(list.notebooks().get(0).getTrip().getId()).isEqualTo(1L);
        assertThat(list.notebooks().get(0).getDayCount()).isEqualTo(2);
        assertThat(list.pending()).isEmpty();
        verify(tripNoteDAO).finishTrip(1L);
    }

    @Test
    void 자동_저장을_껐으면_끝난_여행은_저장_대기로_둔다() {
        when(tripDAO.findAllByMemberId(ME)).thenReturn(List.of(trip(1L, ME, TripStatus.SAVE, "2026-12-11")));
        MemberSettingDTO off = new MemberSettingDTO();
        off.setNoteAutoSave(false);
        when(settingMapper.selectByMemberId(ME)).thenReturn(Optional.of(off));

        TripNoteService.NotebookList list = service.getNotebooks(ME);

        assertThat(list.notebooks()).isEmpty();
        assertThat(list.pending()).extracting(TripDTO::getId).containsExactly(1L);
        verify(tripNoteDAO, never()).finishTrip(anyLong());
    }

    @Test
    void 한_문장은_120자까지이고_빈_글이면_지운다() {
        when(tripNoteDAO.findById(5L)).thenReturn(Optional.of(note(5L, ME)));

        assertThatThrownBy(() -> service.updateSentence(5L, ME, "가".repeat(121))).isInstanceOf(ApiException.class);
        assertThat(service.updateSentence(5L, ME, "   ").getNoteSentence()).isNull();
        verify(tripNoteDAO).updateSentence(5L, null);
        assertThat(service.updateSentence(5L, ME, " 바다가 좋았다 ").getNoteSentence()).isEqualTo("바다가 좋았다");
    }

    @Test
    void 방문_기록은_그날_일정만_받는다() {
        when(tripNoteDAO.findById(5L)).thenReturn(Optional.of(note(5L, ME)));
        when(tripNoteDAO.countSchedulesInDay(11L, List.of(1L, 2L))).thenReturn(1);
        when(tripNoteDAO.countSchedulesInDay(11L, List.of(1L))).thenReturn(1);

        assertThatThrownBy(() -> service.saveVisits(5L, ME, List.of(1L, 2L))).isInstanceOf(ApiException.class);
        assertThat(service.saveVisits(5L, ME, List.of(1L, 1L))).containsExactly(1L);
        verify(tripNoteDAO).replaceVisits(5L, List.of(1L));
    }

    @Test
    void 사진은_하루_10장까지이고_남의_사진은_볼_수_없다() {
        when(tripNoteDAO.findById(5L)).thenReturn(Optional.of(note(5L, ME)));
        when(tripNoteDAO.countPhotos(5L)).thenReturn(10);
        MockMultipartFile photo = new MockMultipartFile("photo", "a.jpg", "image/jpeg", new byte[]{1});
        assertThatThrownBy(() -> service.addPhoto(5L, ME, photo)).isInstanceOf(ApiException.class).hasMessageContaining("10장");
        verify(storage, never()).saveImage(any());

        when(tripNoteDAO.findNoteIdByFileId(30L)).thenReturn(Optional.of(5L));
        assertThatThrownBy(() -> service.getPhoto(30L, 99L)).isInstanceOf(ApiException.class).hasMessageContaining("찾지 못했어요");
    }

    @Test
    void 여행을_지우면_수첩_사진_파일도_지운다() {
        FileDTO file = new FileDTO();
        file.setId(30L);
        when(tripNoteDAO.findFilesByTripId(1L)).thenReturn(List.of(file));

        service.deleteAllForTrip(1L);

        verify(tripNoteDAO).deleteAllByTripId(1L);
        verify(fileMapper).deleteById(30L);
        verify(storage).delete(file);
    }

    static TripDTO trip(Long id, Long memberId, TripStatus status, String end) {
        TripDTO t = new TripDTO();
        t.setId(id);
        t.setMemberId(memberId);
        t.setDestinationId(1L);
        t.setTripStatus(status);
        t.setTripStartDate(LocalDate.parse(end).minusDays(1));
        t.setTripEndDate(LocalDate.parse(end));
        return t;
    }

    static TripDayDTO day(Long id, String title, String date) {
        TripDayDTO d = new TripDayDTO();
        d.setId(id);
        d.setTripId(1L);
        d.setTripDayTitle(title);
        d.setTripDay(LocalDate.parse(date));
        return d;
    }

    static TripNoteDTO note(Long id, Long memberId) {
        TripNoteDTO n = new TripNoteDTO();
        n.setId(id);
        n.setMemberId(memberId);
        n.setTripDayId(11L);
        return n;
    }
}
