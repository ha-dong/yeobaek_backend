package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.TripStatus;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.DestinationDTO;
import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.dto.MemberSettingDTO;
import com.app.yeoback_backend.dto.NotebookDTO;
import com.app.yeoback_backend.dto.TripDTO;
import com.app.yeoback_backend.dto.TripDayDTO;
import com.app.yeoback_backend.dto.TripNoteDTO;
import com.app.yeoback_backend.mapper.FileMapper;
import com.app.yeoback_backend.mapper.MemberSettingMapper;
import com.app.yeoback_backend.repository.DestinationDAO;
import com.app.yeoback_backend.repository.ScheduleDAO;
import com.app.yeoback_backend.repository.TripDAO;
import com.app.yeoback_backend.repository.TripDayDAO;
import com.app.yeoback_backend.repository.TripNoteDAO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 수첩 (일정 쪽) — 여행이 끝나면 날짜마다 수첩 칸(tbl_trip_note)을 만들고,
 * 칸마다 오늘의 한 문장 · 그날의 기억(사진) · 방문 기록을 남긴다.
 *
 *  저장 흐름
 *   - 대상: 저장(save) 상태이고 마지막 날이 오늘(한국 시간)보다 앞인 여행. 작성 중(write) 여행은 수첩이 되지 않는다
 *   - 자동 저장(설정 note_auto_save 켬): 매일 00:10 NoteScheduler + 수첩 목록을 열 때 밀린 여행도 같이 저장
 *   - 수동 저장(끔): 수첩 목록의 "수첩에 저장하기" 버튼 → POST /api/notes/trips/{tripId}
 *   - 저장하면 trip_status = finish → 그 뒤로는 일정을 고칠 수 없다 (TripService.checkEditable)
 *   - 수첩 칸은 (trip_day_id, member_id) 가 unique 라서 자동 · 수동이 겹쳐도 한 번만 만들어진다
 */
@Service
@Slf4j
@Transactional(rollbackFor = Exception.class)
public class TripNoteService {
    static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    static final int SENTENCE_MAX = 120;
    static final int PHOTO_MAX = 10;
    private static final int TITLE_MAX = 255;

    /** 수첩 목록: 수첩에 저장된 여행 + 끝났지만 아직 저장하지 않은 여행(수동 저장 모드) */
    public record NotebookList(List<NotebookDTO> notebooks, List<TripDTO> pending) {}

    /** 수첩 한 권: 여행(일차 · 일정 포함) + 날짜별 수첩 칸 */
    public record TripNotebook(TripDTO trip, List<TripNoteDTO> notes) {}

    private final TripNoteDAO tripNoteDAO;
    private final TripDAO tripDAO;
    private final TripDayDAO tripDayDAO;
    private final ScheduleDAO scheduleDAO;
    private final DestinationDAO destinationDAO;
    private final MemberSettingMapper memberSettingMapper;
    private final FileMapper fileMapper;
    private final FileStorageService fileStorageService;
    private Clock clock = Clock.system(ZONE);

    public TripNoteService(TripNoteDAO tripNoteDAO, TripDAO tripDAO, TripDayDAO tripDayDAO, ScheduleDAO scheduleDAO,
                           DestinationDAO destinationDAO, MemberSettingMapper memberSettingMapper,
                           FileMapper fileMapper, FileStorageService fileStorageService) {
        this.tripNoteDAO = tripNoteDAO;
        this.tripDAO = tripDAO;
        this.tripDayDAO = tripDayDAO;
        this.scheduleDAO = scheduleDAO;
        this.destinationDAO = destinationDAO;
        this.memberSettingMapper = memberSettingMapper;
        this.fileMapper = fileMapper;
        this.fileStorageService = fileStorageService;
    }

    /** 테스트에서 오늘 날짜를 고정할 때 */
    void setClock(Clock clock) {
        this.clock = clock;
    }

    // ===================== 저장 =====================

    /** 자동 저장할 여행 번호 (NoteScheduler 가 한 건씩 autoSave 를 부른다 → 한 건이 실패해도 나머지는 저장) */
    @Transactional(readOnly = true)
    public List<Long> findDueTripIds() {
        return tripNoteDAO.findDueTripIds(today());
    }

    /** 스케줄러 자동 저장: 그사이 상태가 바뀌었으면 건너뛴다 */
    public void autoSave(Long tripId) {
        tripDAO.findById(tripId)
                .filter(trip -> trip.getTripStatus() == TripStatus.SAVE && ended(trip))
                .ifPresent(this::createNotes);
    }

    /** 수동 저장 ("수첩에 저장하기"). 이미 저장된 여행이면 그대로 돌려준다 */
    public TripDTO saveTrip(Long tripId, Long memberId) {
        TripDTO trip = findMyTrip(tripId, memberId);
        if (trip.getTripStatus() == TripStatus.FINISH) return trip;
        if (trip.getTripStatus() != TripStatus.SAVE) {
            throw new ApiException(HttpStatus.CONFLICT, "not_saved", "저장을 마친 여행만 수첩에 담을 수 있어요.");
        }
        if (!ended(trip)) {
            throw new ApiException(HttpStatus.CONFLICT, "not_ended", "여행이 끝난 뒤에 수첩에 저장할 수 있어요.");
        }
        createNotes(trip);
        return trip;
    }

    // 날짜마다 수첩 칸 만들기 → 여행 상태 finish
    private void createNotes(TripDTO trip) {
        String city = destinationDAO.findById(trip.getDestinationId())
                .map(DestinationDTO::getDestinationName)
                .orElse("여행");
        List<TripDayDTO> days = tripDayDAO.findAllByTripId(trip.getId());
        for (int i = 0; i < days.size(); i++) {
            TripDayDTO day = days.get(i);
            tripNoteDAO.saveIfAbsent(day.getId(), trip.getMemberId(), noteTitle(day.getTripDayTitle(), city, i + 1));
        }
        tripNoteDAO.finishTrip(trip.getId());
        trip.setTripStatus(TripStatus.FINISH);
        log.info("수첩 저장: trip={} days={}", trip.getId(), days.size());
    }

    // 그날 제목이 있으면 그대로, 없으면 "부산의 2일차"
    static String noteTitle(String dayTitle, String city, int dayNumber) {
        String title = dayTitle == null || dayTitle.isBlank() ? city + "의 " + dayNumber + "일차" : dayTitle.trim();
        return title.length() > TITLE_MAX ? title.substring(0, TITLE_MAX) : title;
    }

    // ===================== 조회 =====================

    /** 수첩 목록. 자동 저장을 켠 회원이면 밀린 여행(서버가 꺼져 있던 날 등)을 먼저 저장한다 */
    public NotebookList getNotebooks(Long memberId) {
        List<TripDTO> trips = tripDAO.findAllByMemberId(memberId);
        boolean auto = autoSaveOn(memberId);
        List<NotebookDTO> notebooks = new ArrayList<>();
        List<TripDTO> pending = new ArrayList<>();
        for (TripDTO trip : trips) {
            if (trip.getTripStatus() == TripStatus.SAVE && ended(trip)) {
                if (!auto) {
                    pending.add(trip);
                    continue;
                }
                createNotes(trip);
            }
            if (trip.getTripStatus() != TripStatus.FINISH) continue;
            NotebookDTO stats = tripNoteDAO.findStats(trip.getId(), memberId);
            NotebookDTO item = stats == null ? new NotebookDTO() : stats;
            item.setTrip(trip);
            notebooks.add(item);
        }
        return new NotebookList(notebooks, pending);
    }

    /** 수첩 한 권 (날짜별 화면) */
    @Transactional(readOnly = true)
    public TripNotebook getTripNotebook(Long tripId, Long memberId) {
        TripDTO trip = findMyTrip(tripId, memberId);
        if (trip.getTripStatus() != TripStatus.FINISH) {
            throw new ApiException(HttpStatus.CONFLICT, "not_finished", "아직 수첩에 저장하지 않은 여행이에요.");
        }
        List<TripDayDTO> days = tripDayDAO.findAllByTripId(tripId);
        for (TripDayDTO day : days) {
            day.setSchedules(scheduleDAO.findAllByTripDayId(day.getId()));
        }
        trip.setDays(days);

        List<TripNoteDTO> notes = tripNoteDAO.findAllByTripId(tripId, memberId);
        for (TripNoteDTO note : notes) {
            fill(note);
        }
        return new TripNotebook(trip, notes);
    }

    // ===================== 한 문장 · 방문 기록 =====================

    /** 오늘의 한 문장 (빈 글이면 지움) */
    public TripNoteDTO updateSentence(Long noteId, Long memberId, String sentence) {
        TripNoteDTO note = findMyNote(noteId, memberId);
        String text = sentence == null ? "" : sentence.trim();
        if (text.length() > SENTENCE_MAX) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "한 문장은 " + SENTENCE_MAX + "자까지 쓸 수 있어요.");
        }
        tripNoteDAO.updateSentence(noteId, text.isEmpty() ? null : text);
        note.setNoteSentence(text.isEmpty() ? null : text);
        return fill(note);
    }

    /** 다녀온 곳 체크 목록을 통째로 바꾼다 (그날 일정만) */
    public List<Long> saveVisits(Long noteId, Long memberId, List<Long> scheduleIds) {
        TripNoteDTO note = findMyNote(noteId, memberId);
        List<Long> ids = scheduleIds == null ? List.of()
                : scheduleIds.stream().filter(Objects::nonNull).distinct().toList();
        if (tripNoteDAO.countSchedulesInDay(note.getTripDayId(), ids) != ids.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "그날 일정만 체크할 수 있어요.");
        }
        tripNoteDAO.replaceVisits(noteId, ids);
        return ids;
    }

    // ===================== 그날의 기억 (사진) =====================

    /** 사진 올리기 → 새 사진 번호 */
    public Long addPhoto(Long noteId, Long memberId, MultipartFile photo) {
        findMyNote(noteId, memberId);
        if (tripNoteDAO.countPhotos(noteId) >= PHOTO_MAX) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "too_many", "사진은 하루에 " + PHOTO_MAX + "장까지 올릴 수 있어요.");
        }
        FileDTO file = fileStorageService.saveImage(photo);
        try {
            fileMapper.insert(file);
            tripNoteDAO.saveNoteFile(file.getId(), noteId);
        } catch (RuntimeException e) {
            fileStorageService.delete(file); // DB 에 못 넣었으면 디스크에 남은 파일도 지운다
            throw e;
        }
        return file.getId();
    }

    /** 내 수첩 사진만 볼 수 있다 (남의 사진이면 없는 것처럼 404) */
    @Transactional(readOnly = true)
    public FileDTO getPhoto(Long fileId, Long memberId) {
        Long noteId = tripNoteDAO.findNoteIdByFileId(fileId).orElseThrow(this::photoNotFound);
        TripNoteDTO note = tripNoteDAO.findById(noteId).orElseThrow(this::photoNotFound);
        if (!note.getMemberId().equals(memberId)) throw photoNotFound();
        return fileMapper.selectById(fileId).orElseThrow(this::photoNotFound);
    }

    /** 사진 지우기 (연결 → 파일 기록 → 디스크) */
    public void deletePhoto(Long fileId, Long memberId) {
        FileDTO file = getPhoto(fileId, memberId);
        tripNoteDAO.deleteNoteFile(fileId);
        fileMapper.deleteById(fileId);
        fileStorageService.delete(file);
    }

    // ===================== 여행 삭제 =====================

    /** 여행을 지우기 전에 수첩 칸 · 방문 기록 · 사진을 모두 정리 (TripService.deleteTrip) */
    public void deleteAllForTrip(Long tripId) {
        List<FileDTO> files = tripNoteDAO.findFilesByTripId(tripId);
        tripNoteDAO.deleteAllByTripId(tripId);
        for (FileDTO file : files) {
            fileMapper.deleteById(file.getId());
        }
        files.forEach(fileStorageService::delete);
    }

    // ===================== 내부 =====================

    private TripNoteDTO fill(TripNoteDTO note) {
        note.setVisitedScheduleIds(tripNoteDAO.findVisitIds(note.getId()));
        note.setPhotoIds(tripNoteDAO.findPhotoIds(note.getId()));
        return note;
    }

    private TripDTO findMyTrip(Long tripId, Long memberId) {
        TripDTO trip = tripDAO.findById(tripId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "여행을 찾지 못했어요."));
        if (!trip.getMemberId().equals(memberId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "내 여행의 수첩만 볼 수 있어요.");
        }
        return trip;
    }

    private TripNoteDTO findMyNote(Long noteId, Long memberId) {
        TripNoteDTO note = tripNoteDAO.findById(noteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "수첩 기록을 찾지 못했어요."));
        if (!note.getMemberId().equals(memberId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "내 수첩만 고칠 수 있어요.");
        }
        return note;
    }

    private ApiException photoNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "사진을 찾지 못했어요.");
    }

    // 설정이 없으면 기본값(켬)
    private boolean autoSaveOn(Long memberId) {
        return memberSettingMapper.selectByMemberId(memberId)
                .map(MemberSettingDTO::getNoteAutoSave)
                .orElse(true);
    }

    // 마지막 날이 오늘(한국 시간)보다 앞이면 끝난 여행
    private boolean ended(TripDTO trip) {
        return trip.getTripEndDate() != null && trip.getTripEndDate().isBefore(today());
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
