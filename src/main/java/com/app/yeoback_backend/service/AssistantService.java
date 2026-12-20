package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.TripStatus;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.AssistantDTO.*;
import com.app.yeoback_backend.dto.TogetherDTO;
import com.app.yeoback_backend.dto.TripDTO;
import com.app.yeoback_backend.repository.*;
import com.app.yeoback_backend.service.ai.AiServerClient;
import com.app.yeoback_backend.service.assistant.AssistantExtraLoader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * 여백 도우미(챗봇) — 질문에 필요한 정보를 모아 파이썬 AI 서버에 보내고, 답을 확인해서 화면에 준다
 *  - 처음에는 내 여행과 모임만 보낸다. AI 가 수첩 · 취향 · 게시판 등이 더 필요하다고 하면 그것만 찾아(AssistantExtraLoader) 한 번 더 묻는다
 *  - 여행은 아직 끝나지 않은 내 여행만. 여러 개인데 AI 가 하나로 정할 수 없으면 회원에게 골라 달라고 한다
 *  - AI 에 보내지 않는 것: 실명 · 닉네임 · 연락처 · 동행 이름 · 일정 메모 · 사진 · 모임 대화
 *  - AI 가 고른 모임 · 수첩 · 글 번호는 보낸 것 안에 있을 때만 쓴다. 참여 · 만들기는 하지 않는다
 *  - 외부 호출을 기다리는 동안 DB 연결을 잡고 있지 않도록 트랜잭션을 걸지 않는다
 */
@Service
public class AssistantService {
    static final int QUESTION_MAX = 200, HISTORY_MAX = 6, TURN_MAX = 500, CONTENT_MAX = 150;
    static final int TRIP_MAX = 8, GATHERING_MAX = 40;
    private static final Set<String> LINKS = Set.of("gatheringNew", "schedules", "nearby", "privacy", "notebooks", "posts", "friends", "profileEdit");
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final AiServerClient ai;
    private final AssistantDAO assistantDAO;
    private final TripDAO tripDAO;
    private final AssistantExtraLoader extraLoader;
    private final int dailyLimit;

    /** 회원별 오늘 질문 횟수 */
    private final Map<Long, Usage> usage = new HashMap<>();

    private record Usage(LocalDate day, int count) {}

    public AssistantService(AiServerClient ai, AssistantDAO assistantDAO, TripDAO tripDAO, AssistantExtraLoader extraLoader,
                            @Value("${assistant.daily-limit:50}") int dailyLimit) {
        this.ai = ai;
        this.assistantDAO = assistantDAO;
        this.tripDAO = tripDAO;
        this.extraLoader = extraLoader;
        this.dailyLimit = dailyLimit;
    }

    public Answer ask(Long memberId, AskRequest request) {
        String question = request.question() == null ? "" : request.question().strip();
        if (question.isEmpty()) throw invalid("궁금한 내용을 적어 주세요.");
        if (question.length() > QUESTION_MAX) throw invalid("질문은 " + QUESTION_MAX + "자까지 쓸 수 있어요.");

        List<TripDTO> trips = upcomingTrips(memberId);
        boolean chosen = request.tripId() != null;
        if (chosen) {
            trips = trips.stream().filter(t -> t.getId().equals(request.tripId())).toList();
            if (trips.isEmpty()) {
                throw new ApiException(HttpStatus.NOT_FOUND, "trip_not_found", "고른 여행을 찾을 수 없어요. 여행을 다시 골라 주세요.");
            }
        }
        List<TogetherDTO> gatherings = assistantDAO.findGatherings(memberId, GATHERING_MAX);
        AiRequest aiRequest = new AiRequest(question, LocalDateTime.now().format(MINUTE), history(request.history()),
                trips.stream().map(this::toAiTrip).toList(), chosen, gatherings.stream().map(g -> toAiGathering(g, memberId)).toList(), null);

        useOnce(memberId);
        Map<String, Object> extra = Map.of();
        Optional<AiResponse> answer = ai.askAssistant(aiRequest);
        if (answer.isPresent() && answer.get().needTopics() != null && !answer.get().needTopics().isEmpty()) {
            extra = extraLoader.load(memberId, answer.get().needTopics(), answer.get().keywords(), trips);
            answer = ai.askAssistant(aiRequest.withExtra(extra));
        }
        answer = answer.filter(a -> a.text() != null && !a.text().isBlank());
        if (answer.isEmpty()) {
            giveBack(memberId); // AI 가 답하지 못한 질문은 세지 않는다
            return Answer.noAi();
        }
        return toAnswer(answer.get(), chosen ? List.of() : trips, gatherings, extra);
    }

    /** trips: 고를 수 있는 여행 (이미 골랐으면 빈 목록) */
    private static Answer toAnswer(AiResponse a, List<TripDTO> trips, List<TogetherDTO> gatherings, Map<String, Object> extra) {
        if (a.needTrip() && trips.size() > 1) {
            List<TripOption> options = trips.stream()
                    .map(t -> new TripOption(t.getId(), t.getTripTitle(), t.getTripStartDate(), t.getTripEndDate())).toList();
            return new Answer(true, a.text(), options, List.of(), List.of(), List.of(), List.of());
        }
        List<GatheringLink> picked = pick(a.gatheringIds(), gatherings.stream()
                .map(g -> new GatheringLink(g.getId(), g.getTogetherTitle())).toList(), GatheringLink::togetherId);
        List<NoteLink> notes = pick(a.noteTripIds(), rows(extra, AiNotebook.class).filter(AiNotebook::saved)
                .map(n -> new NoteLink(n.tripId(), n.title())).toList(), NoteLink::tripId);
        List<PostLink> posts = pick(a.postIds(), rows(extra, AiPost.class)
                .map(p -> new PostLink(p.id(), p.title())).toList(), PostLink::postId);
        List<String> links = a.links() == null ? List.of() : a.links().stream().filter(LINKS::contains).distinct().toList();
        return new Answer(true, a.text(), List.of(), picked, notes, posts, links);
    }

    /** ids 순서대로, 보낸 것(items) 안에 있는 것만 */
    private static <T> List<T> pick(List<Long> ids, List<T> items, Function<T, Long> idOf) {
        if (ids == null) return List.of();
        return ids.stream().distinct()
                .flatMap(id -> items.stream().filter(i -> idOf.apply(i).equals(id)).limit(1)).toList();
    }

    /** extra 에 담긴 목록들 가운데 type 인 것 */
    private static <T> Stream<T> rows(Map<String, Object> extra, Class<T> type) {
        return extra.values().stream().filter(List.class::isInstance)
                .flatMap(v -> ((List<?>) v).stream()).filter(type::isInstance).map(type::cast);
    }

    // ===================== AI 에 보낼 값 =====================

    /** 아직 끝나지 않은 내 여행 (출발이 가까운 순) */
    private List<TripDTO> upcomingTrips(Long memberId) {
        LocalDate today = LocalDate.now();
        return tripDAO.findAllByMemberId(memberId).stream()
                .filter(t -> t.getTripStartDate() != null && t.getTripEndDate() != null && !t.getTripEndDate().isBefore(today))
                .sorted(Comparator.comparing(TripDTO::getTripStartDate).thenComparing(TripDTO::getId))
                .limit(TRIP_MAX)
                .toList();
    }

    private AiTrip toAiTrip(TripDTO t) {
        return extraLoader.toAiTrip(t.getId(), t.getTripTitle(), t.getDestinationId(), t.getTripStartDate(), t.getTripEndDate(),
                t.getTripStatus() == TripStatus.WRITE);
    }

    private static AiGathering toAiGathering(TogetherDTO g, Long memberId) {
        return new AiGathering(g.getId(), text(g.getTogetherTitle()), cut(g.getTogetherContent(), CONTENT_MAX),
                text(g.getTogetherPurpose()), text(g.getTogetherArea()),
                g.getTogetherStartDate().format(MINUTE), g.getTogetherEndDate().format(MINUTE),
                g.getPlaceName(), g.getTogetherTastes(),
                g.getMemberCount() == null ? 0 : g.getMemberCount(), g.getTogetherMaxMember(), Boolean.TRUE.equals(g.getJoined()),
                memberId.equals(g.getMemberId()));
    }

    /** 최근 대화만, 모르는 역할과 빈 글은 뺀다 */
    private static List<Turn> history(List<Turn> history) {
        if (history == null) return List.of();
        List<Turn> turns = history.stream()
                .filter(t -> t != null && t.text() != null && !t.text().isBlank() && ("user".equals(t.role()) || "assistant".equals(t.role())))
                .map(t -> new Turn(t.role(), cut(t.text(), TURN_MAX)))
                .toList();
        return turns.subList(Math.max(0, turns.size() - HISTORY_MAX), turns.size());
    }

    private static String text(String s) {
        return s == null ? "" : s;
    }

    private static String cut(String s, int max) {
        return s == null ? "" : s.length() <= max ? s : s.substring(0, max);
    }

    // ===================== 하루 횟수 =====================

    private synchronized void useOnce(Long memberId) {
        LocalDate today = LocalDate.now();
        Usage u = usage.get(memberId);
        int count = u == null || !u.day().equals(today) ? 0 : u.count();
        if (count >= dailyLimit) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "daily_limit", "오늘 AI 도우미에게 물을 수 있는 횟수를 모두 썼어요.");
        }
        usage.put(memberId, new Usage(today, count + 1));
        if (usage.size() > 10_000) usage.values().removeIf(x -> !x.day().equals(today));
    }

    private synchronized void giveBack(Long memberId) {
        usage.computeIfPresent(memberId, (id, u) -> new Usage(u.day(), Math.max(0, u.count() - 1)));
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid", message);
    }
}
