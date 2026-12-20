package com.app.yeoback_backend.service.assistant;

import com.app.yeoback_backend.common.enumeration.CompanionStatus;
import com.app.yeoback_backend.dto.*;
import com.app.yeoback_backend.dto.AssistantDTO.*;
import com.app.yeoback_backend.repository.*;
import com.app.yeoback_backend.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 여백 도우미가 질문에 필요하다고 한 정보(topic)만 DB 에서 찾는다. 모두 내 정보이거나 누구나 보는 글이다
 *  notebook 지난 여행 · 수첩 / profile 취향 · 공개 범위 / shared 함께하는 여행 · 동행 초대 상태 / inbox 받은 초대 · 친구 신청
 *  posts 게시판 글 / myPosts 내가 쓴 글 / places 회원 추천 장소
 *  다른 회원의 이름 · 연락처, 일정 메모, 사진은 담지 않는다
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AssistantExtraLoader {
    static final int NOTEBOOK_TRIPS = 20, SHARED_TRIPS = 8, POSTS = 10, MY_POSTS = 10, PLACES = 20, CONTENT_MAX = 150;
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final AssistantDAO assistantDAO;
    private final PostDAO postDAO;
    private final TripCompanionDAO tripCompanionDAO;
    private final MemberRelDAO memberRelDAO;
    private final ProfileService profileService;
    private final TripDayDAO tripDayDAO;
    private final ScheduleDAO scheduleDAO;
    private final DestinationDAO destinationDAO;

    /** 한 주제를 읽지 못해도 나머지로 답할 수 있게, 실패한 주제는 빼고 담는다. 모르는 주제는 무시한다 */
    public Map<String, Object> load(Long memberId, List<String> topics, List<String> keywords, List<TripDTO> myTrips) {
        List<String> words = keywords == null ? List.of() : keywords;
        Map<String, Object> extra = new LinkedHashMap<>();
        for (String topic : new LinkedHashSet<>(topics)) {
            try {
                Object value = switch (topic) {
                    case "notebook" -> notebook(memberId);
                    case "profile" -> profile(memberId);
                    case "shared" -> shared(memberId, myTrips);
                    case "inbox" -> inbox(memberId);
                    case "posts" -> posts(memberId, words);
                    case "myPosts" -> assistantDAO.findMyPosts(memberId, MY_POSTS).stream().map(AssistantExtraLoader::toAiPost).toList();
                    case "places" -> assistantDAO.findPlaces(words, PLACES).stream()
                            .map(p -> new AiPlace(p.getPlaceName(), p.getPlaceAddress(), p.getPlaceKind(), p.getRecommendCount())).toList();
                    default -> null;
                };
                if (value != null) extra.put(topic, value);
            } catch (RuntimeException e) {
                log.warn("도우미 정보를 읽지 못함 {}: {}", topic, e.getClass().getSimpleName());
            }
        }
        return extra;
    }

    private List<AiNotebook> notebook(Long memberId) {
        Map<Long, AiNotebook> trips = new LinkedHashMap<>();
        for (AssistantNoteDTO n : assistantDAO.findNotes(memberId, NOTEBOOK_TRIPS)) {
            AiNotebook trip = trips.computeIfAbsent(n.getTripId(), id -> new AiNotebook(id, n.getTripTitle(), n.getDestinationName(),
                    String.valueOf(n.getTripStartDate()), String.valueOf(n.getTripEndDate()), Boolean.TRUE.equals(n.getSaved()), new ArrayList<>()));
            if (n.getTripDay() != null) {
                trip.days().add(new AiNote(n.getTripDay().toString(), n.getNoteSentence(), n.getVisited(), n.getPlanned()));
            }
        }
        return List.copyOf(trips.values());
    }

    private AiProfile profile(Long memberId) {
        ProfileDTO p = profileService.getProfile(memberId); // 이름 · 연락처 값은 보내지 않고 공개 범위만 쓴다
        return new AiProfile(p.getPreferences(), p.getVibes(), p.getNameVisibility().getValue(), p.getPhoneVisibility().getValue());
    }

    private AiShared shared(Long memberId, List<TripDTO> myTrips) {
        LocalDate today = LocalDate.now();
        // 다가오는 여행을 먼저, 자리가 남으면 지난 여행
        List<SharedTripDTO> all = tripCompanionDAO.findShared(memberId, CompanionStatus.DONE);
        List<SharedTripDTO> sorted = new ArrayList<>(all.stream().filter(t -> !t.getTripEndDate().isBefore(today)).toList());
        all.stream().filter(t -> t.getTripEndDate().isBefore(today)).forEach(sorted::add);
        List<AiTrip> trips = sorted.stream().limit(SHARED_TRIPS).map(t -> toAiTrip(t.getTripId(), t.getTripTitle(), t.getDestinationId(),
                t.getTripStartDate(), t.getTripEndDate(), false)).toList();

        List<AiCompanions> companions = new ArrayList<>();
        for (TripDTO t : myTrips) {
            List<TripCompanionDTO> list = tripCompanionDAO.findAllByTripId(t.getId());
            if (list.isEmpty()) continue;
            companions.add(new AiCompanions(t.getTripTitle(), count(list, CompanionStatus.DONE), count(list, CompanionStatus.PENDING),
                    count(list, CompanionStatus.REJECT), count(list, null)));
        }
        return new AiShared(trips, companions);
    }

    private static long count(List<TripCompanionDTO> list, CompanionStatus status) {
        return list.stream().filter(c -> c.getCompanionStatus() == status).count();
    }

    private AiInbox inbox(Long memberId) {
        List<AiInvite> invites = tripCompanionDAO.findShared(memberId, CompanionStatus.PENDING).stream()
                .map(t -> new AiInvite(t.getTripTitle(), t.getTripStartDate().toString(), t.getTripEndDate().toString())).toList();
        return new AiInbox(invites, memberRelDAO.countReceived(memberId));
    }

    /** 낱말이 있으면 그 글을 찾고, 없으면 인기 글과 새 글 */
    private List<AiPost> posts(Long memberId, List<String> words) {
        List<PostDTO> found = words.isEmpty() ? List.of() : assistantDAO.searchPosts(memberId, words, POSTS);
        if (words.isEmpty()) {
            Map<Long, PostDTO> byId = new LinkedHashMap<>();
            postDAO.findList(memberId, null, true, null, POSTS).forEach(p -> byId.put(p.getId(), p));
            postDAO.findList(memberId, null, false, null, POSTS).forEach(p -> byId.putIfAbsent(p.getId(), p));
            found = List.copyOf(byId.values());
        }
        return found.stream().map(AssistantExtraLoader::toAiPost).toList();
    }

    private static AiPost toAiPost(PostDTO p) {
        String content = p.getPostContent() == null ? "" : p.getPostContent();
        return new AiPost(p.getId(), p.getPostCategory().getValue(), p.getPostTitle(),
                content.length() <= CONTENT_MAX ? content : content.substring(0, CONTENT_MAX),
                p.getPlace() == null ? null : p.getPlace().getPlaceName(), p.getPlace() == null ? null : p.getPlace().getPlaceAddress(),
                p.getPlaceKind(), p.getLikeCount(), p.getCommentCount(), p.getCreatedDatetime().toLocalDate().toString());
    }

    /** 여행 하나를 날짜별 일정과 함께 (일정 메모는 빼고) */
    public AiTrip toAiTrip(Long tripId, String title, Long destinationId, LocalDate start, LocalDate end, boolean draft) {
        String destination = destinationId == null ? null
                : destinationDAO.findById(destinationId).map(DestinationDTO::getDestinationName).orElse(null);
        List<AiDay> days = tripDayDAO.findAllByTripId(tripId).stream()
                .map(d -> new AiDay(d.getTripDay().toString(), scheduleDAO.findAllByTripDayId(d.getId()).stream()
                        .filter(s -> s.getScheduleStartTime() != null)
                        .sorted(Comparator.comparing(ScheduleDTO::getScheduleStartTime))
                        .map(s -> new AiSchedule(s.getScheduleStartTime().format(HM), s.getScheduleTitle() == null ? "" : s.getScheduleTitle(),
                                s.getPlace() == null ? null : s.getPlace().getPlaceName()))
                        .toList()))
                .toList();
        return new AiTrip(tripId, title == null ? "" : title, destination, start.toString(), end.toString(), draft, days);
    }
}
