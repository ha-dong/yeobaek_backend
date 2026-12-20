package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.*;
import com.app.yeoback_backend.repository.PostDAO;
import com.app.yeoback_backend.repository.ScheduleDAO;
import com.app.yeoback_backend.repository.TripDAO;
import com.app.yeoback_backend.repository.TripDayDAO;
import com.app.yeoback_backend.dto.RecommendAiDTO.*;
import com.app.yeoback_backend.service.ai.AiServerClient;
import com.app.yeoback_backend.service.recommend.PlaceSearchClient;
import com.app.yeoback_backend.util.PlaceScorer.Candidate;
import com.app.yeoback_backend.util.PlaceScorer.LatLng;
import com.app.yeoback_backend.util.PlaceScorer.PlaceKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecommendServiceTest {
    static final LatLng ON_THE_WAY = new LatLng(35.1560, 129.1400);

    ScheduleDAO scheduleDAO = mock(ScheduleDAO.class);
    TripDayDAO tripDayDAO = mock(TripDayDAO.class);
    TripDAO tripDAO = mock(TripDAO.class);
    PostDAO postDAO = mock(PostDAO.class);
    FakeAi ai = new FakeAi();
    FakeSearch search = new FakeSearch();
    RecommendService service;

    ScheduleDTO beach = schedule(1L, "해운대 해수욕장", 10, 40, new LatLng(35.1587, 129.1604));
    ScheduleDTO yacht = schedule(2L, "광안리 요트투어", 14, 0, new LatLng(35.1532, 129.1186));

    @BeforeEach
    void setUp() {
        TripDayDTO day = new TripDayDTO();
        day.setId(100L);
        day.setTripId(1000L);
        TripDTO trip = new TripDTO();
        trip.setMemberId(7L);
        when(tripDayDAO.findById(100L)).thenReturn(Optional.of(day));
        when(tripDAO.findById(1000L)).thenReturn(Optional.of(trip));
        when(scheduleDAO.findById(1L)).thenReturn(Optional.of(beach));
        when(scheduleDAO.findById(2L)).thenReturn(Optional.of(yacht));
        when(scheduleDAO.findAllByTripDayId(100L)).thenReturn(List.of(yacht, beach));

        for (int i = 1; i <= 5; i++) {
            search.places.add(found("m" + i, "식당" + i, PlaceKind.MEAL));
            search.places.add(found("c" + i, "카페" + i, PlaceKind.CAFE));
        }
        service = new RecommendService(List.of(search), ai, scheduleDAO, tripDayDAO, tripDAO, postDAO, 3);
    }

    @Test
    void AI_서버를_못_쓰면_점수_상위_5곳을_기본_문장으로_준다() {
        ai.answer = null;

        RecommendDTO result = service.recommend(1L, 7L);

        assertThat(result.isAiUsed()).isFalse();
        assertThat(result.getNextScheduleId()).isEqualTo(2L);
        assertThat(result.getGapStart()).isEqualTo(LocalDateTime.of(2026, 12, 7, 11, 40));
        assertThat(result.getPicks()).hasSize(5).noneMatch(p -> p.isAi());
        assertThat(result.getPicks().get(0).getReason()).contains("여유가 있어요");
        assertThat(result.getPicks().get(0).getPlace().getKakaoPlaceId()).isNotNull();
    }

    @Test
    void AI가_고른_것_중_후보에_없는_id와_중복은_버린다() {
        ai.answer = new GapResponse(List.of(new AiPick("c2", "점심 먹기 좋아요", 50),
                new AiPick("c99", "없는 곳", 30), new AiPick("c2", "중복", 30)));

        RecommendDTO result = service.recommend(1L, 7L);

        assertThat(result.isAiUsed()).isTrue();
        // AI 가 고른 1곳이 맨 앞, 나머지 4곳은 점수 순 (같은 곳은 다시 넣지 않음)
        assertThat(result.getPicks()).hasSize(5);
        assertThat(result.getPicks()).filteredOn(p -> p.isAi()).hasSize(1);
        assertThat(result.getPicks()).extracting(p -> p.getPlace().getPlaceName()).doesNotHaveDuplicates();
        assertThat(result.getPicks().get(0).getReason()).isEqualTo("점심 먹기 좋아요");
        assertThat(result.getPicks().get(0).getStayMinutes()).isEqualTo(50);
        // AI 에 보낸 데이터: 후보는 10곳 이하, 짧은 id 로
        assertThat(ai.sent.candidates()).hasSizeLessThanOrEqualTo(10).first().extracting(AiCandidate::id).isEqualTo("c1");
    }

    @Test
    void AI가_고른_이유가_비면_기본_문장을_넣는다() {
        ai.answer = new GapResponse(List.of(new AiPick("c1", " ", null)));

        RecommendDTO result = service.recommend(1L, 7L);

        assertThat(result.isAiUsed()).isTrue();
        assertThat(result.getPicks()).hasSize(5);
        assertThat(result.getPicks().get(0).getReason()).contains("여유가 있어요");
    }

    @Test
    void 마지막_일정이면_다음_일정이_없다고_알려준다() {
        assertThatThrownBy(() -> service.recommend(2L, 7L))
                .isInstanceOf(ApiException.class).extracting("reason").isEqualTo("no_next");
    }

    @Test
    void 남의_여행은_추천받을_수_없다() {
        assertThatThrownBy(() -> service.recommend(1L, 8L))
                .isInstanceOf(ApiException.class).extracting("reason").isEqualTo("forbidden");
    }

    @Test
    void 하루_횟수를_넘으면_429() {
        ai.answer = null;
        for (int i = 0; i < 3; i++) service.recommend(1L, 7L);

        assertThatThrownBy(() -> service.recommend(1L, 7L))
                .isInstanceOf(ApiException.class).extracting("reason").isEqualTo("daily_limit");
        assertThat(search.calls).isEqualTo(1); // 같은 곳은 캐시에서
    }

    @Test
    void 회원이_추천한_검색_결과는_위로_올라오고_회원_수가_붙는다() {
        ai.answer = null;
        members(memberPlace(1L, "c5", "카페5", "cafe", ON_THE_WAY, 5));

        RecommendDTO result = service.recommend(1L, 7L);

        var c5 = result.getPicks().stream().filter(p -> p.getPlace().getPlaceName().equals("카페5")).findFirst().orElseThrow();
        assertThat(c5.getRecommendCount()).isEqualTo(5);
        // 추천이 없는 다른 카페보다 앞
        assertThat(result.getPicks().stream().filter(p -> p.getKind().equals("cafe")).findFirst().orElseThrow()).isSameAs(c5);
        assertThat(result.getPicks()).filteredOn(p -> p != c5).allMatch(p -> p.getRecommendCount() == 0);
    }

    @Test
    void 검색에_없는_회원_추천_장소도_후보가_되고_캐시는_바뀌지_않는다() {
        ai.answer = null;
        members(memberPlace(9L, null, "숨은 국밥집", "meal", ON_THE_WAY, 3));

        var first = service.recommend(1L, 7L).getPicks().get(0);
        assertThat(first.getPlace().getPlaceName()).isEqualTo("숨은 국밥집");
        assertThat(first.getRecommendCount()).isEqualTo(3);

        members(); // 글이 지워지면 다음 추천부터 바로 빠진다
        assertThat(service.recommend(1L, 7L).getPicks()).noneMatch(p -> p.getPlace().getPlaceName().equals("숨은 국밥집"));
        assertThat(search.calls).isEqualTo(1);
    }

    @Test
    void 추천받은_곳이라도_일정에_있거나_멀면_나오지_않는다() {
        ai.answer = null;
        members(memberPlace(1L, null, "해운대해수욕장", "sight", new LatLng(35.1587, 129.1604), 9),
                memberPlace(2L, null, "먼 곳", "meal", new LatLng(35.3000, 129.1400), 9));

        assertThat(service.recommend(1L, 7L).getPicks())
                .noneMatch(p -> Set.of("해운대해수욕장", "먼 곳").contains(p.getPlace().getPlaceName()));
    }

    @Test
    void 이름이_같고_가까우면_같은_곳으로_본다() {
        ai.answer = null;
        members(memberPlace(1L, null, "식당 1", "meal", ON_THE_WAY, 2));

        assertThat(service.recommend(1L, 7L).getPicks()).noneMatch(p -> p.getPlace().getPlaceName().equals("식당 1"))
                .anyMatch(p -> p.getPlace().getPlaceName().equals("식당1") && p.getRecommendCount() == 2);
    }

    @Test
    void 회원_추천을_못_읽어도_추천은_나온다() {
        ai.answer = null;
        when(postDAO.findRecommendedPlaces(anyDouble(), anyDouble(), anyDouble(), anyDouble(), anyInt()))
                .thenThrow(new IllegalStateException("db"));
        assertThat(service.recommend(1L, 7L).getPicks()).hasSize(5);
    }

    void members(PostPlaceDTO... places) {
        when(postDAO.findRecommendedPlaces(anyDouble(), anyDouble(), anyDouble(), anyDouble(), anyInt())).thenReturn(List.of(places));
    }

    static PostPlaceDTO memberPlace(Long id, String kakaoId, String name, String kind, LatLng at, int count) {
        PostPlaceDTO p = new PostPlaceDTO();
        p.setId(id);
        p.setKakaoPlaceId(kakaoId);
        p.setPlaceName(name);
        p.setPlaceLat(at.lat());
        p.setPlaceLng(at.lng());
        p.setPlaceKind(kind);
        p.setRecommendCount(count);
        return p;
    }

    static ScheduleDTO schedule(long id, String title, int h, int m, LatLng at) {
        ScheduleDTO s = new ScheduleDTO();
        s.setId(id);
        s.setTripDayId(100L);
        s.setScheduleTitle(title);
        s.setScheduleStartTime(LocalDateTime.of(2026, 12, 7, h, m));
        PlaceDTO p = new PlaceDTO();
        p.setPlaceName(title);
        p.setPlaceLat(at.lat());
        p.setPlaceLng(at.lng());
        s.setPlace(p);
        return s;
    }

    static PlaceSearchClient.Found found(String id, String name, PlaceKind kind) {
        return new PlaceSearchClient.Found(new Candidate(id, name, ON_THE_WAY, kind, null, null, null), "부산 수영구", id, null);
    }

    /** answer 가 null 이면 파이썬 서버를 쓸 수 없는 상태 */
    static class FakeAi extends AiServerClient {
        GapResponse answer = new GapResponse(List.of());
        GapRequest sent;

        FakeAi() { super("http://127.0.0.1:1", ""); }

        @Override
        public Optional<GapResponse> pickForGap(GapRequest request) {
            sent = request;
            return Optional.ofNullable(answer);
        }
    }

    static class FakeSearch implements PlaceSearchClient {
        List<Found> places = new ArrayList<>();
        int calls;

        public String name() { return "kakao"; }
        public boolean available() { return true; }
        public boolean supports(boolean inKorea) { return inKorea; }
        public List<Found> search(LatLng center, int radiusM) { calls++; return places; }
    }
}
