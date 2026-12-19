package com.app.yeoback_backend.dto;

import com.app.yeoback_backend.common.enumeration.PostCategory;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 자유게시판 글 (tbl_post)
 *  - 쓰기 · 수정 요청에서는 postCategory · postTitle · postContent · placeId · placeKind 만 읽는다
 *  - 목록에서는 postContent 가 앞부분만, photoIds 는 첫 장만 들어 있다
 */
@Getter @Setter @ToString
@EqualsAndHashCode(of = "id")
@NoArgsConstructor
public class PostDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long memberId;              // 글쓴이
    private String memberAlias;
    private String avatarUrl;           // 글쓴이 프로필 사진 (없으면 null)
    private PostCategory postCategory;  // talk · place
    private String postTitle;
    private String postContent;
    private Long placeId;               // 붙인 장소 (선택)
    private String placeKind;           // meal · cafe · sight · culture · shopping · other
    private PlaceDTO place;
    private LocalDateTime createdDatetime;
    private LocalDateTime updatedDatetime;

    // 사진 번호 (tbl_file_post) → GET /api/files/{번호}
    private List<Long> photoIds = new ArrayList<>();
    private int photoCount;

    private int likeCount;
    private int commentCount;
    private boolean liked;              // 보는 회원이 좋아요를 눌렀는지
}
