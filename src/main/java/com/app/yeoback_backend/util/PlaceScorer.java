package com.app.yeoback_backend.util;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 일정 빈 시간에 들르기 좋은 장소 점수 매기기 (AI 추천 1~3단계 중 3단계)
 *
 *  1) 거르기: 시간이 모자라거나, 문을 닫았거나, 이미 일정에 있거나, 너무 돌아가는 곳은 뺀다
 *  2) 점수: 동선 · 시간 맞춤 · 평판 · 시간대 · 다양성 을 0~1 로 매겨 가중치로 더한다
 *     여백 회원이 자유게시판에서 추천한 곳은 추천한 회원 수만큼 점수를 조금 더한다 (최대 0.15)
 *  3) LLM 에 넘길 후보: 점수 순으로 고르되 종류마다 개수를 제한해 골고루 남긴다
 *
 * 외부 호출이 없는 순수 계산이라 단위 테스트로 기준을 고정할 수 있다.
 * 이동 시간은 직선 거리 × 보정값으로 어림한다 (나중에 길찾기 API 로 바꿀 수 있게 travelMinutes 하나에 모아 둠).
 */
public final class PlaceScorer {
    private PlaceScorer() {}

    // ───────────── 기준값 ─────────────
    /** 직선 거리 → 실제 길 거리 보정 */
    static final double ROAD_FACTOR = 1.3;
    /** 이 거리(길 거리)까지는 걸어간다고 본다 */
    static final double WALK_LIMIT_M = 1_500;
    /** 걷기 75m/분 (4.5km/h) */
    static final double WALK_M_PER_MIN = 75;
    /** 대중교통 · 차 333m/분 (20km/h) + 기다리는 시간 */
    static final double RIDE_M_PER_MIN = 333;
    static final double RIDE_WAIT_MIN = 5;
    /** 다음 일정 전 여유 */
    static final long BUFFER_MIN = 10;
    /** 이보다 짧은 빈 시간에는 추천하지 않는다 */
    public static final long MIN_GAP_MIN = 30;
    /** 이만큼 넘게 돌아가는 곳은 뺀다 */
    static final double MAX_DETOUR_M = 3_000;
    /** 이름이 같고 이 거리 안이면 이미 일정에 있는 장소로 본다 */
    static final double SAME_PLACE_M = 100;
    /** 평점이 이보다 낮고 리뷰가 충분하면 뺀다 */
    static final double LOW_RATING = 3.5;
    static final int LOW_RATING_MIN_REVIEWS = 30;
    /** 베이즈 평균의 기준 리뷰 수 */
    static final int PRIOR_REVIEWS = 50;
    /** 평점 정보가 하나도 없을 때 쓰는 평균 평점 */
    static final double DEFAULT_PRIOR_RATING = 4.0;
    /** 영업시간을 모르는 곳의 점수 보정 */
    static final double UNKNOWN_HOURS_FACTOR = 0.85;
    /** 여백 회원 추천 점수: 회원이 이만큼 추천하면 최대. 추천이 없는 곳은 점수가 그대로다 */
    static final double MAX_RECOMMEND_BONUS = 0.15;
    static final int FULL_RECOMMENDS = 5;

    // ───────────── 입력 · 출력 ─────────────

    public record LatLng(double lat, double lng) {}

    /** 장소 종류. 종류마다 머무는 시간을 다르게 본다 */
    public enum PlaceKind {
        MEAL(60), CAFE(40), SIGHT(60), CULTURE(75), SHOPPING(45), OTHER(40);

        public final int stayMinutes;

        PlaceKind(int stayMinutes) {
            this.stayMinutes = stayMinutes;
        }

        /** 카카오 로컬 category_group_code → 종류 */
        public static PlaceKind fromKakao(String groupCode) {
            if (groupCode == null) return OTHER;
            return switch (groupCode) {
                case "FD6" -> MEAL;
                case "CE7" -> CAFE;
                case "AT4" -> SIGHT;
                case "CT1" -> CULTURE;
                case "MT1" -> SHOPPING;
                default -> OTHER;
            };
        }

        /** 구글 Places primaryType / types → 종류 (앞에 있는 것부터 본다) */
        public static PlaceKind fromGoogle(List<String> types) {
            if (types == null) return OTHER;
            for (String t : types) {
                if (t == null) continue;
                if (t.equals("cafe") || t.equals("coffee_shop") || t.equals("bakery") || t.equals("tea_house")) return CAFE;
                if (t.endsWith("restaurant") || t.equals("food_court") || t.equals("meal_takeaway")) return MEAL;
                if (t.equals("museum") || t.equals("art_gallery") || t.equals("performing_arts_theater") || t.equals("cultural_center")) return CULTURE;
                if (t.equals("tourist_attraction") || t.equals("park") || t.equals("historical_landmark")
                        || t.equals("beach") || t.equals("observation_deck") || t.equals("garden")) return SIGHT;
                if (t.equals("shopping_mall") || t.equals("market") || t.equals("department_store")) return SHOPPING;
            }
            return OTHER;
        }
    }

    /**
     * 영업 시간 한 구간. close 가 open 보다 이르면 다음 날 새벽까지 연다는 뜻.
     * close 가 null 이면 24시간 영업 (구글은 24시간 영업을 닫는 시각 없이 준다).
     */
    public record OpenPeriod(DayOfWeek day, LocalTime open, LocalTime close) {}

    /**
     * 빈 시간 하나
     * @param start  앞 일정이 끝나는 시각 (일정에 끝 시각이 없으므로 앞 일정 시작 + 머무는 시간으로 넣는다)
     * @param end    뒤 일정이 시작하는 시각
     * @param from   앞 일정 장소 (없으면 뒤 일정 장소나 여행지 중심을 넣는다)
     * @param to     뒤 일정 장소 (없으면 앞 일정 장소나 여행지 중심을 넣는다)
     * @param prevKind 앞 일정 종류 (모르면 null)
     * @param nextKind 뒤 일정 종류 (모르면 null)
     * @param mealPlanned 이 근처 시간에 이미 식사 일정이 있는지
     * @param excludeIds 이미 일정에 있는 장소의 외부 id (카카오 · 구글)
     * @param existing 이미 일정에 있는 장소 (이름 + 좌표, 외부 id 가 없는 장소까지 거르기 위함)
     */
    public record Gap(LocalDateTime start, LocalDateTime end, LatLng from, LatLng to,
                      PlaceKind prevKind, PlaceKind nextKind, boolean mealPlanned,
                      Set<String> excludeIds, List<NamedPoint> existing) {
        public Gap {
            Objects.requireNonNull(start, "start");
            Objects.requireNonNull(end, "end");
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            excludeIds = excludeIds == null ? Set.of() : excludeIds;
            existing = existing == null ? List.of() : existing;
        }

        public long minutes() {
            return Duration.between(start, end).toMinutes();
        }
    }

    public record NamedPoint(String name, LatLng at) {}

    /**
     * 지도 API 에서 받은 후보 하나
     * @param rating      평점 (카카오는 없음 → null)
     * @param reviewCount 리뷰 수 (카카오는 없음 → null)
     * @param hours       영업 시간 (모르면 null)
     */
    public record Candidate(String placeId, String name, LatLng at, PlaceKind kind,
                            Double rating, Integer reviewCount, List<OpenPeriod> hours) {
        public Candidate {
            kind = kind == null ? PlaceKind.OTHER : kind;
        }
    }

    /** 항목별 가중치 (합이 1 이 되게 잡는다). 나중에 application.yaml 이나 학습 결과로 바꿀 수 있다 */
    public record Weights(double detour, double timeFit, double quality, double timeOfDay, double diversity) {
        public static final Weights DEFAULT = new Weights(0.30, 0.20, 0.20, 0.20, 0.10);
    }

    /** 이동 · 시간 계산 결과 (LLM 에 추천 이유의 근거로 같이 넘긴다) */
    public record Fit(long moveInMin, long stayMin, long moveOutMin, long slackMin,
                      long detourM, LocalDateTime arrival, Boolean openKnown) {}

    /** 항목별 점수 (0~1) */
    public record Breakdown(double detour, double timeFit, double quality, double timeOfDay, double diversity) {}

    /** recommends: 이 장소를 추천한 여백 회원 수 */
    public record Scored(Candidate candidate, double score, Fit fit, Breakdown breakdown, int recommends) {}

    // ───────────── 진입점 ─────────────

    /** 후보 전체를 거르고 점수를 매겨 높은 순으로 돌려준다 */
    public static List<Scored> scoreAll(Gap gap, List<Candidate> candidates, Weights weights) {
        return scoreAll(gap, candidates, weights, Map.of());
    }

    /** recommends: 후보의 placeId → 추천한 여백 회원 수 (없으면 0) */
    public static List<Scored> scoreAll(Gap gap, List<Candidate> candidates, Weights weights, Map<String, Integer> recommends) {
        if (gap.minutes() < MIN_GAP_MIN || candidates == null || candidates.isEmpty()) return List.of();
        Weights w = weights == null ? Weights.DEFAULT : weights;
        double prior = priorRating(candidates);

        List<Scored> result = new ArrayList<>();
        for (Candidate c : candidates) {
            if (c == null || c.at() == null) continue;
            Fit fit = fitOf(gap, c);
            if (rejected(gap, c, fit)) continue;

            Breakdown b = new Breakdown(
                    detourScore(fit),
                    timeFitScore(fit),
                    qualityScore(c, prior),
                    timeOfDayScore(gap, fit, c),
                    diversityScore(gap, c));
            double total = w.detour() * b.detour()
                    + w.timeFit() * b.timeFit()
                    + w.quality() * b.quality()
                    + w.timeOfDay() * b.timeOfDay()
                    + w.diversity() * b.diversity();
            if (c.hours() == null) total *= UNKNOWN_HOURS_FACTOR;
            int fans = c.placeId() == null ? 0 : recommends.getOrDefault(c.placeId(), 0);
            result.add(new Scored(c, round(clamp(total + recommendBonus(fans))), fit, b, fans));
        }
        result.sort(Comparator.comparingDouble(Scored::score).reversed());
        return result;
    }

    /**
     * LLM 에 넘길 후보: 점수 순으로 limit 개까지, 한 종류는 perKind 개까지.
     * (식당만 20개 남는 일을 막는다. 자리가 남으면 점수 순으로 마저 채운다)
     */
    public static List<Scored> pickForLlm(List<Scored> sorted, int limit, int perKind) {
        List<Scored> picked = new ArrayList<>();
        List<Scored> rest = new ArrayList<>();
        Map<PlaceKind, Integer> count = new EnumMap<>(PlaceKind.class);
        for (Scored s : sorted) {
            if (picked.size() >= limit) break;
            int n = count.getOrDefault(s.candidate().kind(), 0);
            if (n < perKind) {
                picked.add(s);
                count.put(s.candidate().kind(), n + 1);
            } else {
                rest.add(s);
            }
        }
        for (Scored s : rest) {
            if (picked.size() >= limit) break;
            picked.add(s);
        }
        picked.sort(Comparator.comparingDouble(Scored::score).reversed());
        return picked;
    }

    // ───────────── 1. 이동 · 시간 ─────────────

    static Fit fitOf(Gap gap, Candidate c) {
        double in = distanceM(gap.from(), c.at());
        double out = distanceM(c.at(), gap.to());
        double direct = distanceM(gap.from(), gap.to());

        long moveIn = travelMinutes(in);
        long moveOut = travelMinutes(out);
        long stay = c.kind().stayMinutes;
        long need = moveIn + stay + moveOut + BUFFER_MIN;
        long detour = Math.round(Math.max(0, in + out - direct) * ROAD_FACTOR);
        LocalDateTime arrival = gap.start().plusMinutes(moveIn);
        Boolean open = c.hours() == null ? null : isOpen(c.hours(), arrival, arrival.plusMinutes(stay));
        return new Fit(moveIn, stay, moveOut, gap.minutes() - need, detour, arrival, open);
    }

    /** 직선 거리(m) → 이동 시간(분). 가까우면 걷기, 멀면 대중교통 · 차 */
    static long travelMinutes(double straightM) {
        double road = straightM * ROAD_FACTOR;
        if (road <= WALK_LIMIT_M) return Math.round(road / WALK_M_PER_MIN);
        return Math.round(road / RIDE_M_PER_MIN + RIDE_WAIT_MIN);
    }

    /** 두 좌표 사이 직선 거리 (m, 하버사인) */
    public static double distanceM(LatLng a, LatLng b) {
        double r = 6_371_000;
        double dLat = Math.toRadians(b.lat() - a.lat());
        double dLng = Math.toRadians(b.lng() - a.lng());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * r * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** [arrive, leave] 동안 계속 열려 있는지 (전날 밤부터 이어지는 영업도 본다) */
    static boolean isOpen(List<OpenPeriod> periods, LocalDateTime arrive, LocalDateTime leave) {
        for (OpenPeriod p : periods) {
            if (p == null || p.day() == null || p.open() == null) continue;
            if (p.close() == null) return true; // 24시간 영업
            for (LocalDate base : List.of(arrive.toLocalDate().minusDays(1), arrive.toLocalDate())) {
                if (base.getDayOfWeek() != p.day()) continue;
                LocalDateTime from = base.atTime(p.open());
                LocalDateTime to = p.close().isAfter(p.open())
                        ? base.atTime(p.close())
                        : base.plusDays(1).atTime(p.close());
                if (!arrive.isBefore(from) && !leave.isAfter(to)) return true;
            }
        }
        return false;
    }

    // ───────────── 2. 거르기 ─────────────

    static boolean rejected(Gap gap, Candidate c, Fit fit) {
        if (fit.slackMin() < 0) return true;                                   // 다음 일정에 늦음
        if (Boolean.FALSE.equals(fit.openKnown())) return true;                // 머무는 동안 문을 닫음
        if (fit.detourM() > MAX_DETOUR_M) return true;                         // 너무 돌아감
        if (c.placeId() != null && gap.excludeIds().contains(c.placeId())) return true;
        for (NamedPoint e : gap.existing()) {                                  // 이미 일정에 있음
            if (e == null || e.at() == null) continue;
            if (samePlace(e.name(), e.at(), c.name(), c.at())) return true;
        }
        return c.rating() != null && c.rating() < LOW_RATING
                && c.reviewCount() != null && c.reviewCount() >= LOW_RATING_MIN_REVIEWS;
    }

    /** 이름이 같고 100m 안이면 같은 장소로 본다 (외부 id 로 비교할 수 없을 때) */
    public static boolean samePlace(String nameA, LatLng a, String nameB, LatLng b) {
        return sameName(nameA, nameB) && distanceM(a, b) <= SAME_PLACE_M;
    }

    private static boolean sameName(String a, String b) {
        if (a == null || b == null) return false;
        return a.replaceAll("\\s+", "").equalsIgnoreCase(b.replaceAll("\\s+", ""));
    }

    // ───────────── 3. 항목별 점수 (0~1) ─────────────

    /** 덜 돌아갈수록 높다 */
    static double detourScore(Fit fit) {
        return clamp(1 - fit.detourM() / MAX_DETOUR_M);
    }

    /** 남는 시간이 10~30분이면 가장 좋다. 빠듯하면 조금, 너무 많이 남으면 천천히 깎는다 */
    static double timeFitScore(Fit fit) {
        long slack = fit.slackMin();
        if (slack < 10) return 0.5 + 0.05 * slack;
        if (slack <= 30) return 1.0;
        return Math.max(0.2, 1 - (slack - 30) / 120.0);
    }

    /** 베이즈 평균 평점 (리뷰가 적으면 전체 평균 쪽으로 당긴다) → 3.0~5.0 을 0~1 로. 평점이 없으면 중립 0.5 */
    static double qualityScore(Candidate c, double prior) {
        if (c.rating() == null) return 0.5;
        int v = c.reviewCount() == null ? 0 : Math.max(0, c.reviewCount());
        double bayes = (v * c.rating() + PRIOR_REVIEWS * prior) / (v + PRIOR_REVIEWS);
        return clamp((bayes - 3.0) / 2.0);
    }

    /** 도착 시각에 어울리는 종류인지 (점심 · 저녁엔 식당, 오후엔 카페, 낮엔 관광지) */
    static double timeOfDayScore(Gap gap, Fit fit, Candidate c) {
        LocalTime t = fit.arrival().toLocalTime();
        boolean mealTime = between(t, 11, 0, 14, 0) || between(t, 17, 0, 20, 0);
        boolean afternoon = between(t, 14, 0, 17, 0);
        boolean daytime = between(t, 9, 0, 18, 0);
        boolean night = !t.isBefore(LocalTime.of(21, 0)) || t.isBefore(LocalTime.of(6, 0));

        return switch (c.kind()) {
            case MEAL -> mealTime ? (gap.mealPlanned() ? 0.4 : 1.0) : 0.3;
            case CAFE -> afternoon ? 1.0 : 0.6;
            case SIGHT -> night ? 0.3 : (daytime ? 0.9 : 0.6);
            case CULTURE -> daytime ? 0.9 : 0.3;
            case SHOPPING -> night ? 0.4 : 0.7;
            case OTHER -> 0.4;
        };
    }

    /** 회원 추천 가산점: 1명 약 0.06, 5명부터 0.15. 처음 몇 명이 크게, 뒤로 갈수록 조금씩 오른다 */
    static double recommendBonus(int members) {
        if (members <= 0) return 0;
        return MAX_RECOMMEND_BONUS * clamp(Math.log(1 + members) / Math.log(1 + FULL_RECOMMENDS));
    }

    /** 앞뒤 일정과 같은 종류면 깎는다 (박물관 다음 또 박물관). 앞뒤 종류를 모르면 거의 중립 */
    static double diversityScore(Gap gap, Candidate c) {
        if (gap.prevKind() == null && gap.nextKind() == null) return 0.8;
        if (c.kind() == gap.prevKind() || c.kind() == gap.nextKind()) return 0.3;
        return 1.0;
    }

    // ───────────── 도구 ─────────────

    /** 후보들의 평균 평점 (베이즈 평균의 기준점). 평점 있는 후보가 5곳보다 적으면 평균이 흔들리므로 4.0 */
    static double priorRating(List<Candidate> candidates) {
        double sum = 0;
        int n = 0;
        for (Candidate c : candidates) {
            if (c != null && c.rating() != null) {
                sum += c.rating();
                n++;
            }
        }
        return n < 5 ? DEFAULT_PRIOR_RATING : sum / n;
    }

    private static boolean between(LocalTime t, int h1, int m1, int h2, int m2) {
        return !t.isBefore(LocalTime.of(h1, m1)) && t.isBefore(LocalTime.of(h2, m2));
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double round(double v) {
        return Math.round(v * 1000) / 1000.0;
    }
}
