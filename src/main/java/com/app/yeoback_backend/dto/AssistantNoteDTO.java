package com.app.yeoback_backend.dto;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/** 여백 도우미가 볼 지난 여행의 하루 (AssistantMapper.selectNotes 한 줄) */
@Getter @Setter @ToString
@NoArgsConstructor
public class AssistantNoteDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long tripId;
    private String tripTitle;
    private String destinationName;
    private LocalDate tripStartDate;
    private LocalDate tripEndDate;
    private Boolean saved;          // 수첩에 저장했는지 (여행 상태 finish)
    private LocalDate tripDay;
    private String noteSentence;
    private String visited;         // 다녀왔다고 표시한 곳 (쉼표로 이음)
    private String planned;         // 그날 일정에 있던 곳 (쉼표로 이음)
}
