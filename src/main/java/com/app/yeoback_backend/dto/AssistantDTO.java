package com.app.yeoback_backend.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 여백 도우미(챗봇)가 주고받는 값 */
public final class AssistantDTO {
    private AssistantDTO() {}

    // ===================== 화면 ↔ Spring =====================

    /** tripId: 회원이 고른 기준 여행 (아직 안 골랐으면 null). history: 이 질문 앞의 대화 (오래된 순) */
    public record AskRequest(String question, Long tripId, List<Turn> history) {}

    /** role: user · assistant */
    public record Turn(String role, String text) {}

    /**
     * aiUsed 가 false 면 AI 를 쓰지 못한 것이라 화면이 정해진 답을 보여 준다 (text 는 null).
     * trips 가 있으면 어느 여행인지 골라 달라는 질문이다.
     */
    public record Answer(boolean aiUsed, String text, List<TripOption> trips, List<GatheringLink> gatherings,
                         List<NoteLink> notes, List<PostLink> posts, List<String> links) {
        public static Answer noAi() {
            return new Answer(false, null, List.of(), List.of(), List.of(), List.of(), List.of());
        }
    }

    public record TripOption(Long tripId, String title, LocalDate startDate, LocalDate endDate) {}

    public record GatheringLink(Long togetherId, String title) {}

    /** 수첩을 볼 수 있는 여행 */
    public record NoteLink(Long tripId, String title) {}

    public record PostLink(Long postId, String title) {}

    // ===================== Spring ↔ 파이썬 AI 서버 (yeoback_AI/domain/assistant.py 와 같은 이름) =====================

    public record AiRequest(String question, String now, List<Turn> history, List<AiTrip> trips, boolean tripChosen,
                            List<AiGathering> gatherings, Map<String, Object> extra) {
        /** AI 가 달라고 한 정보를 담아 다시 묻는다 */
        public AiRequest withExtra(Map<String, Object> extra) {
            return new AiRequest(question, now, history, trips, tripChosen, gatherings, extra);
        }
    }

    public record AiTrip(Long id, String title, String destination, String startDate, String endDate, boolean draft,
                         List<AiDay> days) {}

    public record AiDay(String date, List<AiSchedule> schedules) {}

    public record AiSchedule(String time, String title, String place) {}

    public record AiGathering(Long id, String title, String content, String kind, String area, String start, String end,
                              String place, String tastes, int people, int maxPeople, boolean joined, boolean mine) {}

    /** needTopics 가 있으면 답이 아니라, 그 정보를 extra 에 담아 다시 보내 달라는 뜻이다 */
    public record AiResponse(String text, boolean needTrip, List<String> needTopics, List<String> keywords,
                             List<Long> gatheringIds, List<Long> noteTripIds, List<Long> postIds, List<String> links) {}

    // ---------- extra 에 담는 값 ----------

    /** saved: 수첩에 저장한 여행인지 (false 면 끝났지만 아직 저장하지 않은 여행) */
    public record AiNotebook(Long tripId, String title, String destination, String startDate, String endDate, boolean saved,
                             List<AiNote> days) {}

    /** visited: 다녀왔다고 표시한 곳, planned: 일정에 있던 곳 */
    public record AiNote(String date, String sentence, String visited, String planned) {}

    public record AiProfile(List<String> tastes, List<String> keywords, String nameVisibility, String phoneVisibility) {}

    public record AiShared(List<AiTrip> trips, List<AiCompanions> companions) {}

    /** 내 여행의 동행 수 (이름은 보내지 않는다) */
    public record AiCompanions(String tripTitle, long accepted, long waiting, long rejected, long notMember) {}

    public record AiInbox(List<AiInvite> tripInvites, int friendRequests) {}

    public record AiInvite(String tripTitle, String startDate, String endDate) {}

    public record AiPost(Long id, String category, String title, String content, String place, String address, String placeKind,
                         int likes, int comments, String date) {}

    public record AiPlace(String name, String address, String kind, int recommends) {}
}
