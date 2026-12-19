package com.app.yeoback_backend.util;

import com.app.yeoback_backend.util.PlaceScorer.Candidate;
import com.app.yeoback_backend.util.PlaceScorer.Gap;
import com.app.yeoback_backend.util.PlaceScorer.LatLng;
import com.app.yeoback_backend.util.PlaceScorer.NamedPoint;
import com.app.yeoback_backend.util.PlaceScorer.OpenPeriod;
import com.app.yeoback_backend.util.PlaceScorer.PlaceKind;
import com.app.yeoback_backend.util.PlaceScorer.Scored;
import com.app.yeoback_backend.util.PlaceScorer.Weights;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PlaceScorerTest {
    // 해운대 해수욕장 → 광안리 해수욕장 (직선 약 4.6km)
    static final LatLng HAEUNDAE = new LatLng(35.1587, 129.1604);
    static final LatLng GWANGALLI = new LatLng(35.1532, 129.1186);
    // 두 곳 사이 길목 (민락 · 수영 쪽)
    static final LatLng ON_THE_WAY = new LatLng(35.1560, 129.1400);
    // 동선에서 많이 벗어난 곳 (서면)
    static final LatLng FAR_AWAY = new LatLng(35.1578, 129.0597);

    // 2026-12-07 은 월요일
    static Gap lunchGap() {
        return new Gap(LocalDateTime.of(2026, 12, 7, 11, 40), LocalDateTime.of(2026, 12, 7, 14, 0),
                HAEUNDAE, GWANGALLI, PlaceKind.SIGHT, PlaceKind.SIGHT, false, Set.of(), List.of());
    }

    static Candidate place(String id, PlaceKind kind, LatLng at, Double rating, Integer reviews) {
        return new Candidate(id, id, at, kind, rating, reviews, null);
    }

    @Test
    void 점심_시간에는_길목의_식당이_카페보다_높다() {
        List<Scored> result = PlaceScorer.scoreAll(lunchGap(), List.of(
                place("cafe", PlaceKind.CAFE, ON_THE_WAY, 4.5, 300),
                place("meal", PlaceKind.MEAL, ON_THE_WAY, 4.5, 300)), Weights.DEFAULT);

        assertThat(result).extracting(s -> s.candidate().placeId()).containsExactly("meal", "cafe");
    }

    @Test
    void 회원_추천은_다섯_명까지_점수를_더하고_없으면_그대로다() {
        assertThat(PlaceScorer.recommendBonus(0)).isZero();
        assertThat(PlaceScorer.recommendBonus(1)).isBetween(0.05, 0.07);
        assertThat(PlaceScorer.recommendBonus(5)).isEqualTo(0.15);
        assertThat(PlaceScorer.recommendBonus(100)).isEqualTo(0.15);

        List<Candidate> two = List.of(place("a", PlaceKind.MEAL, ON_THE_WAY, null, null), place("b", PlaceKind.MEAL, ON_THE_WAY, null, null));
        List<Scored> plain = PlaceScorer.scoreAll(lunchGap(), two, null);
        List<Scored> loved = PlaceScorer.scoreAll(lunchGap(), two, null, java.util.Map.of("b", 1));
        assertThat(loved).extracting(s -> s.candidate().placeId()).containsExactly("b", "a");
        assertThat(loved.get(1).score()).isEqualTo(plain.get(0).score());
        assertThat(loved.get(0).recommends()).isEqualTo(1);
    }

    @Test
    void 너무_돌아가는_곳은_뺀다() {
        List<Scored> result = PlaceScorer.scoreAll(lunchGap(), List.of(
                place("far", PlaceKind.MEAL, FAR_AWAY, 4.9, 2000)), Weights.DEFAULT);

        assertThat(result).isEmpty();
    }

    @Test
    void 시간이_모자라면_뺀다() {
        Gap shortGap = new Gap(LocalDateTime.of(2026, 12, 7, 12, 0), LocalDateTime.of(2026, 12, 7, 12, 50),
                HAEUNDAE, GWANGALLI, null, null, false, Set.of(), List.of());

        // 이동만 왕복 30분 가까이 걸려 식당 60분을 넣을 수 없다
        assertThat(PlaceScorer.scoreAll(shortGap, List.of(
                place("meal", PlaceKind.MEAL, ON_THE_WAY, 4.5, 100)), Weights.DEFAULT)).isEmpty();
    }

    @Test
    void 빈_시간이_30분보다_짧으면_추천하지_않는다() {
        Gap tiny = new Gap(LocalDateTime.of(2026, 12, 7, 12, 0), LocalDateTime.of(2026, 12, 7, 12, 20),
                HAEUNDAE, HAEUNDAE, null, null, false, Set.of(), List.of());

        assertThat(PlaceScorer.scoreAll(tiny, List.of(
                place("cafe", PlaceKind.CAFE, HAEUNDAE, 4.5, 100)), Weights.DEFAULT)).isEmpty();
    }

    @Test
    void 머무는_동안_문을_닫으면_빼고_전날_밤부터_여는_곳은_통과한다() {
        // 월요일 휴무 (일요일 18:00 ~ 월요일 02:00 만 영업)
        Candidate closedAtLunch = new Candidate("bar", "bar", ON_THE_WAY, PlaceKind.MEAL, 4.5, 100,
                List.of(new OpenPeriod(DayOfWeek.SUNDAY, LocalTime.of(18, 0), LocalTime.of(2, 0))));
        Candidate allDay = new Candidate("24h", "24h", ON_THE_WAY, PlaceKind.MEAL, 4.5, 100,
                List.of(new OpenPeriod(DayOfWeek.SUNDAY, LocalTime.MIDNIGHT, null)));

        List<Scored> result = PlaceScorer.scoreAll(lunchGap(), List.of(closedAtLunch, allDay), Weights.DEFAULT);

        assertThat(result).extracting(s -> s.candidate().placeId()).containsExactly("24h");
        assertThat(PlaceScorer.isOpen(closedAtLunch.hours(),
                LocalDateTime.of(2026, 12, 7, 0, 30), LocalDateTime.of(2026, 12, 7, 1, 30))).isTrue();
    }

    @Test
    void 이미_일정에_있는_장소는_뺀다() {
        Gap gap = new Gap(LocalDateTime.of(2026, 12, 7, 11, 40), LocalDateTime.of(2026, 12, 7, 14, 0),
                HAEUNDAE, GWANGALLI, null, null, false,
                Set.of("K1"), List.of(new NamedPoint("해운대 밀면", ON_THE_WAY)));

        List<Scored> result = PlaceScorer.scoreAll(gap, List.of(
                new Candidate("K1", "다른 이름", ON_THE_WAY, PlaceKind.MEAL, 4.5, 100, null),
                new Candidate("K2", "해운대밀면", ON_THE_WAY, PlaceKind.MEAL, 4.5, 100, null),
                new Candidate("K3", "옆집 국밥", ON_THE_WAY, PlaceKind.MEAL, 4.5, 100, null)), Weights.DEFAULT);

        assertThat(result).extracting(s -> s.candidate().placeId()).containsExactly("K3");
    }

    @Test
    void 리뷰가_적은_만점보다_리뷰가_많은_높은_평점이_낫다() {
        List<Scored> result = PlaceScorer.scoreAll(lunchGap(), List.of(
                place("few", PlaceKind.MEAL, ON_THE_WAY, 5.0, 2),
                place("many", PlaceKind.MEAL, ON_THE_WAY, 4.6, 800)), Weights.DEFAULT);

        assertThat(result.get(0).candidate().placeId()).isEqualTo("many");
    }

    @Test
    void 앞뒤_일정과_같은_종류는_깎인다() {
        List<Scored> result = PlaceScorer.scoreAll(lunchGap(), List.of(
                place("sight", PlaceKind.SIGHT, ON_THE_WAY, null, null),
                place("culture", PlaceKind.CULTURE, ON_THE_WAY, null, null)), Weights.DEFAULT);

        assertThat(result.get(0).breakdown().diversity()).isGreaterThan(result.get(1).breakdown().diversity());
        assertThat(result.get(0).candidate().placeId()).isEqualTo("culture");
    }

    @Test
    void LLM_후보는_종류마다_개수를_제한하고_남는_자리를_채운다() {
        List<Candidate> list = new ArrayList<>();
        for (int i = 0; i < 10; i++) list.add(place("meal" + i, PlaceKind.MEAL, ON_THE_WAY, 4.8, 500));
        for (int i = 0; i < 2; i++) list.add(place("cafe" + i, PlaceKind.CAFE, ON_THE_WAY, 3.9, 50));

        List<Scored> picked = PlaceScorer.pickForLlm(PlaceScorer.scoreAll(lunchGap(), list, Weights.DEFAULT), 8, 3);

        assertThat(picked).hasSize(8);
        assertThat(picked).filteredOn(s -> s.candidate().kind() == PlaceKind.CAFE).hasSize(2);
    }

    @Test
    void 종류_매핑() {
        assertThat(PlaceKind.fromKakao("FD6")).isEqualTo(PlaceKind.MEAL);
        assertThat(PlaceKind.fromKakao("CE7")).isEqualTo(PlaceKind.CAFE);
        assertThat(PlaceKind.fromGoogle(List.of("korean_restaurant", "restaurant"))).isEqualTo(PlaceKind.MEAL);
        assertThat(PlaceKind.fromGoogle(List.of("museum", "tourist_attraction"))).isEqualTo(PlaceKind.CULTURE);
    }
}
