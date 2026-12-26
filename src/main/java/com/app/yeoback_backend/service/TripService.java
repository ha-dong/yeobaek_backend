package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.CompanionStatus;
import com.app.yeoback_backend.common.enumeration.DestinationType;
import com.app.yeoback_backend.common.enumeration.TripCategory;
import com.app.yeoback_backend.common.enumeration.TripStatus;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.DestinationDTO;
import com.app.yeoback_backend.dto.PlaceDTO;
import com.app.yeoback_backend.dto.ScheduleDTO;
import com.app.yeoback_backend.dto.TripCompanionDTO;
import com.app.yeoback_backend.dto.TripDTO;
import com.app.yeoback_backend.dto.TripDayDTO;
import com.app.yeoback_backend.repository.DestinationDAO;
import com.app.yeoback_backend.repository.PlaceDAO;
import com.app.yeoback_backend.repository.ScheduleDAO;
import com.app.yeoback_backend.repository.TripCompanionDAO;
import com.app.yeoback_backend.repository.TripDAO;
import com.app.yeoback_backend.repository.TripDayDAO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class TripService {
    private final TripDAO tripDAO;
    private final TripCompanionDAO tripCompanionDAO;
    private final TripDayDAO tripDayDAO;
    private final ScheduleDAO scheduleDAO;
    private final PlaceDAO placeDAO;
    private final DestinationDAO destinationDAO;
    private final TripNoteService tripNoteService;

    // ===================== 여행 =====================

    // 여행 만들기 (여행 → 동행 → 일차 → 일정 순서로 저장)
    public TripDTO createTrip(TripDTO tripDTO, Long memberId) {
        tripDTO.setMemberId(memberId);
        // 국내 = 국내 도시, 해외 = 나라, 출발지 = 나라 / 제목이 없으면 '일본 여행' 처럼 채운다
        checkTrip(tripDTO);
        // 상태를 안 보내면 '작성 중'으로 시작
        if (tripDTO.getTripStatus() == null) {
            tripDTO.setTripStatus(TripStatus.WRITE);
        }
        // 1. 여행 저장 → tripDTO에 새 id가 채워짐
        tripDAO.save(tripDTO);
        Long tripId = tripDTO.getId();

        // 2. 동행 저장
        saveCompanions(tripId, memberId, tripDTO.getCompanions(), List.of());

        // 3. 일차 저장 (화면에서 안 보냈으면 출발일~도착일로 자동 생성)
        List<TripDayDTO> days = tripDTO.getDays();
        if (days == null || days.isEmpty()) {
            days = makeDays(tripDTO.getTripStartDate(), tripDTO.getTripEndDate());
            tripDTO.setDays(days);
        }
        for (TripDayDTO day : days) {
            day.setTripId(tripId);
            tripDayDAO.save(day);

            // 4. 그 일차의 일정 저장
            for (ScheduleDTO schedule : nullToEmpty(day.getSchedules())) {
                schedule.setTripDayId(day.getId());
                schedule.setMemberId(memberId);
                savePlace(schedule);
                scheduleDAO.save(schedule);
            }
        }
        return tripDTO;
    }

    // 여행 한 건 조회 (동행 · 일차 · 일정까지 모두 담아서)
    @Transactional(readOnly = true)
    public TripDTO getTrip(Long id, Long memberId) {
        TripDTO tripDTO = findMyTrip(id, memberId);

        tripDTO.setCompanions(tripCompanionDAO.findAllByTripId(id));

        List<TripDayDTO> days = tripDayDAO.findAllByTripId(id);
        for (TripDayDTO day : days) {
            day.setSchedules(scheduleDAO.findAllByTripDayId(day.getId()));
        }
        tripDTO.setDays(days);
        return tripDTO;
    }

    // 내 여행 목록 (목록 화면이라 동행 · 일차는 담지 않음)
    @Transactional(readOnly = true)
    public List<TripDTO> getMyTrips(Long memberId) {
        return tripDAO.findAllByMemberId(memberId);
    }

    // 여행 수정 (여행 정보 + 동행은 지우고 다시 저장 + 기간이 바뀌면 일차를 맞춘다)
    //  일정은 일정 API(schedule/add · update · delete)로 따로 저장한다 (자동 저장)
    public void updateTrip(TripDTO tripDTO, Long memberId) {
        TripDTO before = findMyTrip(tripDTO.getId(), memberId);
        checkEditable(before);
        tripDTO.setMemberId(memberId);
        checkTrip(tripDTO);
        // 완료(finish)는 수첩에 저장할 때만 바뀐다 (TripNoteService) → 화면이 보낸 finish 는 무시
        if (tripDTO.getTripStatus() == null || tripDTO.getTripStatus() == TripStatus.FINISH) {
            tripDTO.setTripStatus(before.getTripStatus());
        }
        tripDAO.update(tripDTO);

        List<TripCompanionDTO> beforeCompanions = tripCompanionDAO.findAllByTripId(tripDTO.getId());
        tripCompanionDAO.deleteAllByTripId(tripDTO.getId());
        saveCompanions(tripDTO.getId(), memberId, tripDTO.getCompanions(), beforeCompanions);

        syncDays(tripDTO.getId(), tripDTO.getTripStartDate(), tripDTO.getTripEndDate());
    }

    // 여행 기간에 맞춰 일차 맞추기: 기간 밖 일차는 일정과 함께 지우고, 새로 생긴 날짜는 일차를 만든다
    private void syncDays(Long tripId, LocalDate startDate, LocalDate endDate) {
        Set<LocalDate> existing = new HashSet<>();
        for (TripDayDTO day : tripDayDAO.findAllByTripId(tripId)) {
            LocalDate date = day.getTripDay();
            if (date.isBefore(startDate) || date.isAfter(endDate)) {
                scheduleDAO.deleteAllByTripDayId(day.getId());
                tripDayDAO.delete(day.getId());
            } else {
                existing.add(date);
            }
        }
        for (TripDayDTO day : makeDays(startDate, endDate)) {
            if (existing.contains(day.getTripDay())) continue;
            day.setTripId(tripId);
            tripDayDAO.save(day);
        }
    }

    // 여행 값 확인 (만들기 · 수정 공통)
    private void checkTrip(TripDTO tripDTO) {
        if (tripDTO.getTripCategory() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "국내 · 해외를 골라 주세요.");
        }
        if (tripDTO.getTripStartDate() == null || tripDTO.getTripEndDate() == null
                || tripDTO.getTripEndDate().isBefore(tripDTO.getTripStartDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "여행 날짜를 확인해 주세요.");
        }
        DestinationDTO destination = tripDTO.getDestinationId() == null ? null
                : destinationDAO.findById(tripDTO.getDestinationId()).orElse(null);
        boolean domestic = tripDTO.getTripCategory() == TripCategory.DOMESTIC;
        if (destination == null || (domestic ? !destination.isDomesticCity() : !destination.isOverseasCountry())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid",
                    domestic ? "국내 여행은 도시를 골라 주세요." : "해외 여행은 나라를 골라 주세요.");
        }
        DestinationDTO departure = tripDTO.getDepartureId() == null ? null
                : destinationDAO.findById(tripDTO.getDepartureId()).orElse(null);
        if (departure == null || departure.getDestinationType() != DestinationType.COUNTRY) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "출발 나라를 골라 주세요.");
        }
        if (tripDTO.getTripTitle() == null || tripDTO.getTripTitle().isBlank()) {
            tripDTO.setTripTitle(destination.getDestinationName() + " 여행");
        }
    }

    // 여행 삭제 (저장의 반대 순서: 일정 → 일차 → 동행 → 여행)
    public void deleteTrip(Long id, Long memberId) {
        findMyTrip(id, memberId);
        tripNoteService.deleteAllForTrip(id); // 수첩 칸 · 방문 기록 · 사진 먼저 (일차를 참조하므로)
        scheduleDAO.deleteAllByTripId(id);
        tripDayDAO.deleteAllByTripId(id);
        tripCompanionDAO.deleteAllByTripId(id);
        tripDAO.delete(id);
    }

    // ===================== 일차 =====================

    // 일차 제목 수정
    public void updateDay(TripDayDTO tripDayDTO, Long memberId) {
        TripDayDTO day = tripDayDAO.findById(tripDayDTO.getId())
                .orElseThrow(() -> notFound("일차를 찾지 못했어요."));
        checkEditable(findMyTrip(day.getTripId(), memberId));
        tripDayDAO.update(tripDayDTO);
    }

    // ===================== 일차별 일정 =====================

    // 일차의 일정 목록
    @Transactional(readOnly = true)
    public List<ScheduleDTO> getSchedules(Long tripDayId, Long memberId) {
        checkMyDay(tripDayId, memberId);
        return scheduleDAO.findAllByTripDayId(tripDayId);
    }

    // 일정 추가
    public ScheduleDTO addSchedule(ScheduleDTO scheduleDTO, Long memberId) {
        checkEditable(checkMyDay(scheduleDTO.getTripDayId(), memberId));
        scheduleDTO.setMemberId(memberId);
        savePlace(scheduleDTO);
        scheduleDAO.save(scheduleDTO);
        return scheduleDTO;
    }

    // 일정 수정
    public void updateSchedule(ScheduleDTO scheduleDTO, Long memberId) {
        ScheduleDTO schedule = scheduleDAO.findById(scheduleDTO.getId())
                .orElseThrow(() -> notFound("일정을 찾지 못했어요."));
        checkEditable(checkMyDay(schedule.getTripDayId(), memberId));
        // 장소를 새로 골랐으면 찾거나 저장해서 연결 (장소를 지웠으면 placeId 가 null 로 온다)
        savePlace(scheduleDTO);
        scheduleDAO.update(scheduleDTO);
    }

    // 일정 삭제
    public void deleteSchedule(Long id, Long memberId) {
        ScheduleDTO schedule = scheduleDAO.findById(id)
                .orElseThrow(() -> notFound("일정을 찾지 못했어요."));
        checkEditable(checkMyDay(schedule.getTripDayId(), memberId));
        scheduleDAO.delete(id);
    }

    // ===================== 내부에서만 쓰는 메서드 =====================

    // 로그인한 회원 id (JWT에는 이메일이 들어 있어서 이메일로 조회)
    @Transactional(readOnly = true)
    public Long getMemberIdByEmail(String memberEmail) {
        return tripDAO.findMemberIdByEmail(memberEmail)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", message);
    }

    // 내 여행인지 확인하고 가져오기
    private TripDTO findMyTrip(Long id, Long memberId) {
        TripDTO tripDTO = tripDAO.findById(id)
                .orElseThrow(() -> notFound("여행을 찾지 못했어요."));
        if (!tripDTO.getMemberId().equals(memberId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "내 여행만 볼 수 있어요.");
        }
        return tripDTO;
    }

    // 일차가 내 여행에 속하는지 확인 → 그 여행
    private TripDTO checkMyDay(Long tripDayId, Long memberId) {
        TripDayDTO day = tripDayDAO.findById(tripDayId)
                .orElseThrow(() -> notFound("일차를 찾지 못했어요."));
        return findMyTrip(day.getTripId(), memberId);
    }

    // 수첩에 저장된(완료) 여행은 일정을 고칠 수 없다 — 수첩이 일정을 그대로 참조하기 때문
    private void checkEditable(TripDTO trip) {
        if (trip.getTripStatus() == TripStatus.FINISH) {
            throw new ApiException(HttpStatus.CONFLICT, "finished", "수첩에 저장된 여행은 고칠 수 없어요.");
        }
    }

    // 일정의 장소 저장 (이미 저장된 장소면 그 id 사용, 없으면 새로 저장) 후 placeId 연결
    private void savePlace(ScheduleDTO schedule) {
        PlaceDTO place = schedule.getPlace();
        if (place == null) {
            return;
        }
        if (place.getId() == null) {
            PlaceDTO savedPlace = null;
            if (place.getGooglePlaceId() != null || place.getKakaoPlaceId() != null) {
                savedPlace = placeDAO.findByExternalId(place.getGooglePlaceId(), place.getKakaoPlaceId()).orElse(null);
            }
            if (savedPlace != null) {
                place.setId(savedPlace.getId());
            } else {
                placeDAO.save(place);
            }
        }
        schedule.setPlaceId(place.getId());
    }

    // 동행 저장. before: 고치기 전 동행 (이미 있던 회원은 초대 상태를 그대로 잇는다)
    private void saveCompanions(Long tripId, Long ownerId, List<TripCompanionDTO> companions, List<TripCompanionDTO> before) {
        Map<Long, TripCompanionDTO> beforeMembers = new HashMap<>();
        for (TripCompanionDTO companion : before) {
            if (companion.getMemberId() != null) beforeMembers.put(companion.getMemberId(), companion);
        }
        Set<Long> added = new HashSet<>();
        for (TripCompanionDTO companion : nullToEmpty(companions)) {
            companion.setTripId(tripId);
            // 관계 드롭다운의 '선택 안 함' · 빈 값은 저장하지 않는다
            String relation = companion.getCompanionRelation();
            if (relation == null || relation.isBlank() || "선택 안 함".equals(relation.trim())) {
                companion.setCompanionRelation(null);
            }
            if (companion.getMemberId() != null) {
                setMemberCompanion(companion, ownerId, beforeMembers.get(companion.getMemberId()), added);
            } else {
                // 비회원 동행: 초대 상태 없음, 이름은 필수
                companion.setCompanionStatus(null);
                if (companion.getCompanionName() == null || companion.getCompanionName().isBlank()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "함께 가는 사람의 이름을 입력해 주세요.");
                }
            }
            tripCompanionDAO.save(companion);
        }
    }

    // 회원 동행: 이름은 닉네임, 초대 상태는 화면이 보낸 값을 믿지 않고 서버가 정한다 (처음엔 대기)
    private void setMemberCompanion(TripCompanionDTO companion, Long ownerId, TripCompanionDTO before, Set<Long> added) {
        Long memberId = companion.getMemberId();
        if (memberId.equals(ownerId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "나는 이미 인원에 들어 있어요.");
        }
        if (!added.add(memberId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "같은 회원을 두 번 넣을 수 없어요.");
        }
        if (before != null) {
            // 이미 있던 동행은 그 사이 탈퇴했어도 여행을 고칠 수 있게 다시 확인하지 않는다
            companion.setCompanionName(before.getCompanionName());
            companion.setCompanionStatus(before.getCompanionStatus());
            return;
        }
        companion.setCompanionName(tripCompanionDAO.findActiveMemberAlias(memberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "함께 갈 회원을 찾을 수 없어요.")));
        companion.setCompanionStatus(CompanionStatus.PENDING);
    }

    // 출발일 ~ 도착일로 일차 만들기 (11.09~11.11 → 11.09, 11.10, 11.11)
    private List<TripDayDTO> makeDays(LocalDate startDate, LocalDate endDate) {
        List<TripDayDTO> days = new ArrayList<>();
        if (startDate == null || endDate == null) {
            return days;
        }
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            TripDayDTO day = new TripDayDTO();
            day.setTripDay(date);
            days.add(day);
        }
        return days;
    }

    // null 목록을 빈 목록으로 (for문에서 오류 방지)
    private <T> List<T> nullToEmpty(List<T> list) {
        return list == null ? new ArrayList<>() : list;
    }
}