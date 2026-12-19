package com.app.yeoback_backend.dto;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/** 자유게시판 댓글 (tbl_post_comment). 쓰기 요청에서는 commentContent 만 읽는다 */
@Getter @Setter @ToString
@EqualsAndHashCode(of = "id")
@NoArgsConstructor
public class PostCommentDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long postId;
    private Long memberId;
    private String memberAlias;
    private String avatarUrl;
    private String commentContent;
    private LocalDateTime createdDatetime;
}
