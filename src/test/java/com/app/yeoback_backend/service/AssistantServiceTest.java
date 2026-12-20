package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.CompanionStatus;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.AssistantDTO.*;
import com.app.yeoback_backend.dto.*;
import com.app.yeoback_backend.repository.*;
import com.app.yeoback_backend.service.ai.AiServerClient;
import com.app.yeoback_backend.service.assistant.AssistantExtraLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** 여백 도우미 */
class AssistantServiceTest {
    static final Long ME = 7L;

    AiServerClient ai = mock(AiServerClient.class);
    AssistantDAO assistantDAO = mock(AssistantDAO.class);
    TripDAO tripDAO = mock(TripDAO.class);
    TripCompanionDAO companionDAO = mock(TripCompanionDAO.class);
    MemberRelDAO memberRelDAO = mock(MemberRelDAO.class);
    AssistantExtraLoader loader = new AssistantExtraLoader(assistantDAO, mock(PostDAO.class), companionDAO, memberRelDAO,
            mock(ProfileService.class), mock(TripDayDAO.class), mock(ScheduleDAO.class), mock(DestinationDAO.class));
    AssistantService service = new AssistantService(ai, assistantDAO, tripDAO, loader, 2);

    @BeforeEach
    void setUp() {
        // 끝난 여행(1) · 나중 여행(2) · 가까운 여행(3)
        when(tripDAO.findAllByMemberId(ME)).thenReturn(List.of(trip(2, 20), trip(3, 5), trip(1, -10)));
        when(assistantDAO.findGatherings(eq(ME), anyInt())).thenReturn(List.of(gathering(5)));
    }

    @Test
    void 끝난_여행은_빼고_가까운_순으로_보낸다() {
        reply(answer("답", false, List.of(), List.of()));
        service.ask(ME, new AskRequest("모임 있어?", null, null));
        AiRequest sent = sent();
        assertThat(sent.trips()).extracting(AiTrip::id).containsExactly(3L, 2L);
        assertThat(sent.tripChosen()).isFalse();
    }

    @Test
    void 여행이_여러_개면_골라_달라고_한다() {
        reply(answer("어느 여행이요?", true, List.of(5L), List.of("schedules")));
        Answer a = service.ask(ME, new AskRequest("내 여행이랑 겹치는 모임?", null, null));
        assertThat(a.trips()).extracting(TripOption::tripId).containsExactly(3L, 2L);
        assertThat(a.gatherings()).isEmpty();
    }

    @Test
    void 고른_여행_하나만_보내고_다시_묻지_않는다() {
        reply(answer("답", true, List.of(), List.of()));
        Answer a = service.ask(ME, new AskRequest("겹치는 모임?", 2L, null));
        assertThat(sent().trips()).extracting(AiTrip::id).containsExactly(2L);
        assertThat(a.trips()).isEmpty();
    }

    @Test
    void 남의_여행이나_끝난_여행은_고를_수_없다() {
        assertThatThrownBy(() -> service.ask(ME, new AskRequest("질문", 99L, null))).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.ask(ME, new AskRequest("질문", 1L, null))).isInstanceOf(ApiException.class);
        verifyNoInteractions(ai);
    }

    @Test
    void 보낸_모임과_아는_버튼만_보여준다() {
        reply(answer("답", false, List.of(99L, 5L), List.of("hack", "privacy")));
        Answer a = service.ask(ME, new AskRequest("질문", null, null));
        assertThat(a.gatherings()).containsExactly(new GatheringLink(5L, "모임5"));
        assertThat(a.links()).containsExactly("privacy");
    }

    @Test
    void 최근_대화_여섯_개만_보내고_모르는_역할은_뺀다() {
        reply(answer("답", false, null, null));
        List<Turn> turns = IntStream.range(0, 9).mapToObj(i -> new Turn(i == 8 ? "system" : "user", "말" + i)).toList();
        service.ask(ME, new AskRequest("질문", null, turns));
        assertThat(sent().history()).extracting(Turn::text).containsExactly("말2", "말3", "말4", "말5", "말6", "말7");
    }

    @Test
    void AI를_못_쓰면_횟수를_세지_않고_하루_횟수를_넘으면_막는다() {
        when(ai.askAssistant(any())).thenReturn(Optional.empty());
        for (int i = 0; i < 5; i++) assertThat(service.ask(ME, new AskRequest("질문", null, null)).aiUsed()).isFalse();

        reply(answer("답", false, null, null));
        service.ask(ME, new AskRequest("질문", null, null));
        service.ask(ME, new AskRequest("질문", null, null));
        assertThatThrownBy(() -> service.ask(ME, new AskRequest("질문", null, null))).hasMessageContaining("횟수");
    }

    @Test
    void 빈_질문과_긴_질문은_거절한다() {
        assertThatThrownBy(() -> service.ask(ME, new AskRequest("  ", null, null))).hasMessageContaining("적어 주세요");
        assertThatThrownBy(() -> service.ask(ME, new AskRequest("가".repeat(201), null, null))).hasMessageContaining("200자");
        verifyNoInteractions(ai);
    }

    @Test
    void AI가_수첩을_달라고_하면_찾아서_한_번_더_묻는다() {
        when(assistantDAO.findNotes(eq(ME), anyInt())).thenReturn(List.of(note(1, true, "좋았다"), note(1, true, null), note(8, false, null)));
        when(ai.askAssistant(any())).thenReturn(
                Optional.of(new AiResponse("", false, List.of("notebook", "모르는주제"), List.of(), null, null, null, null)),
                Optional.of(new AiResponse("경주요", false, List.of("posts"), null, null, List.of(8L, 99L, 1L), List.of(3L), null)));

        Answer a = service.ask(ME, new AskRequest("수첩에 뭐 있지?", null, null));

        ArgumentCaptor<AiRequest> captor = ArgumentCaptor.forClass(AiRequest.class);
        verify(ai, times(2)).askAssistant(captor.capture()); // 더 달라고 해도 두 번까지만
        assertThat(captor.getAllValues().get(0).extra()).isNull();
        assertThat(captor.getAllValues().get(1).extra()).containsOnlyKeys("notebook");
        assertThat(a.text()).isEqualTo("경주요");
        assertThat(a.notes()).containsExactly(new NoteLink(1L, "지난여행1")); // 저장하지 않은 여행과 없는 번호는 버린다
        assertThat(a.posts()).isEmpty();
    }

    @Test
    void 동행은_이름_없이_수만_보내고_한_주제가_실패해도_나머지는_담는다() {
        TripCompanionDTO waiting = new TripCompanionDTO();
        waiting.setCompanionStatus(CompanionStatus.PENDING);
        waiting.setCompanionName("비밀이름");
        TripCompanionDTO outsider = new TripCompanionDTO();
        outsider.setCompanionName("비밀이름");
        when(companionDAO.findAllByTripId(3L)).thenReturn(List.of(waiting, outsider));
        when(memberRelDAO.countReceived(ME)).thenThrow(new IllegalStateException());

        var extra = loader.load(ME, List.of("inbox", "shared"), null, List.of(trip(3, 5)));

        assertThat(extra).containsOnlyKeys("shared");
        assertThat(((AiShared) extra.get("shared")).companions()).containsExactly(new AiCompanions("여행3", 0, 1, 0, 1));
        assertThat(extra.toString()).doesNotContain("비밀이름");
    }

    private static AssistantNoteDTO note(long tripId, boolean saved, String sentence) {
        AssistantNoteDTO n = new AssistantNoteDTO();
        n.setTripId(tripId);
        n.setTripTitle("지난여행" + tripId);
        n.setSaved(saved);
        n.setTripDay(LocalDate.now().minusDays(30));
        n.setNoteSentence(sentence);
        return n;
    }

    private static AiResponse answer(String text, boolean needTrip, List<Long> gatheringIds, List<String> links) {
        return new AiResponse(text, needTrip, null, null, gatheringIds, null, null, links);
    }

    private void reply(AiResponse response) {
        when(ai.askAssistant(any())).thenReturn(Optional.of(response));
    }

    private AiRequest sent() {
        ArgumentCaptor<AiRequest> captor = ArgumentCaptor.forClass(AiRequest.class);
        verify(ai).askAssistant(captor.capture());
        return captor.getValue();
    }

    private static TripDTO trip(long id, int startInDays) {
        TripDTO t = new TripDTO();
        t.setId(id);
        t.setTripTitle("여행" + id);
        t.setTripStartDate(LocalDate.now().plusDays(startInDays));
        t.setTripEndDate(LocalDate.now().plusDays(startInDays + 2));
        return t;
    }

    private static TogetherDTO gathering(long id) {
        TogetherDTO g = new TogetherDTO();
        g.setId(id);
        g.setTogetherTitle("모임" + id);
        g.setTogetherMaxMember(4);
        g.setTogetherStartDate(LocalDateTime.now().plusDays(1));
        g.setTogetherEndDate(LocalDateTime.now().plusDays(1).plusHours(2));
        return g;
    }
}
