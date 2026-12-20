package com.app.yeoback_backend.dto;

import java.util.List;

/** 일정 빈 시간 추천 때 파이썬 AI 서버와 주고받는 값 (yeoback_AI/domain/recommend.py 와 같은 이름) */
public final class RecommendAiDTO {
    private RecommendAiDTO() {}

    public record GapRequest(String date, String dayOfWeek, GapTime gap, ScheduleInfo before, ScheduleInfo after,
                             boolean mealPlannedNearby, List<AiCandidate> candidates) {}

    public record GapTime(String start, String end, long minutes) {}

    public record ScheduleInfo(String title, String start, String place) {}

    /** id: 이번 요청에서만 쓰는 짧은 번호 (c1, c2 …) */
    public record AiCandidate(String id, String name, String kind, Double rating, Integer reviewCount, String arrive,
                              long stayMinutes, long detourM, long slackMin, Boolean openConfirmed,
                              int memberRecommends, double score) {}

    public record GapResponse(List<AiPick> picks) {}

    public record AiPick(String id, String reason, Integer stayMinutes) {}
}
