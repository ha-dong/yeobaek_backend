package com.app.yeoback_backend.dto;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 일정 빈 시간 AI 추천 결과 (POST /api/recommend/gap)
 *  picks 가 비어 있으면 message 로 이유를 보여준다 (빈 시간이 짧음 · 근처에 맞는 곳 없음 등)
 */
@Getter @Setter @ToString
@NoArgsConstructor
public class RecommendDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long scheduleId;              // 이 일정 다음의 빈 시간
    private Long nextScheduleId;          // 빈 시간이 끝나는 다음 일정
    private LocalDateTime gapStart;       // 앞 일정이 끝났다고 보는 시각 (앞 일정 시작 + 60분)
    private LocalDateTime gapEnd;         // 다음 일정 시작
    private String provider;              // 장소 검색: kakao · google
    private boolean aiUsed;               // AI 가 고른 곳이 하나라도 있는지 (false 면 모두 점수 순 · 기본 문장)
    private String message;               // picks 가 비었을 때 안내 문구
    private List<Pick> picks = new ArrayList<>();      // 최대 5곳: AI 가 고른 곳(최대 3) → 점수 순

    /** 추천 장소 하나. 일정에 추가할 때 place 정보를 그대로 ScheduleDTO.place 로 보내면 된다 */
    @Getter @Setter @ToString
    @Builder
    @NoArgsConstructor @AllArgsConstructor
    public static class Pick implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        private PlaceDTO place;                    // 이름 · 주소 · 좌표 · 카카오/구글 장소 id
        private String kind;                       // meal · cafe · sight · culture · shopping · other
        private String reason;                     // 추천 이유 한 문장
        private Integer stayMinutes;               // 머무를 시간 (분)
        private LocalDateTime suggestedStartTime;  // 도착 예상 시각 (일정 시작 시간으로 쓰기)
        private Long detourM;                      // 동선에서 더 돌아가는 거리 (m)
        private Long moveInMin;                    // 앞 일정에서 가는 시간 (분, 어림)
        private Long slackMin;                     // 다음 일정까지 남는 여유 (분)
        private Double rating;                     // 평점 (구글만)
        private Integer reviewCount;               // 리뷰 수 (구글만)
        private Boolean openConfirmed;             // 영업시간 확인 여부 (null: 모름)
        private Double score;                      // 점수 (0~1)
        private int recommendCount;                // 자유게시판에서 추천한 여백 회원 수 (없으면 0)
        private boolean ai;                        // AI 가 고른 곳인지 (false: 점수 순으로 더한 곳 · 기본 문장)
    }
}
