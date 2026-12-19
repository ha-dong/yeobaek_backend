package com.app.yeoback_backend.dto;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 자유게시판 글 · 댓글 신고 (tbl_post_report)
 *  - 신고 요청에서는 reportReason · reportContent 만 읽는다
 *  - 아래쪽 신고 대상 정보는 관리자 목록에서만 채운다
 */
@Getter @Setter @ToString
@EqualsAndHashCode(of = "id")
@NoArgsConstructor
public class PostReportDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long reporterId;
    private String reporterAlias;
    private Long postId;
    private Long commentId;         // 댓글 신고일 때만
    private String reportReason;    // spam · abuse · sexual · privacy · fake · other
    private String reportContent;
    private String reportStatus;    // pending · done · reject
    private LocalDateTime createdDatetime;

    // 신고 대상
    private Long targetMemberId;
    private String targetAlias;
    private String postTitle;
    private String targetContent;
    private boolean targetHidden;
}
