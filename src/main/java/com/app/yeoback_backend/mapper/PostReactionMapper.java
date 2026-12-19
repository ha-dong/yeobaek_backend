package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.PostCommentDTO;
import com.app.yeoback_backend.dto.PostReportDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PostReactionMapper {
    // 좋아요 (이미 눌렀으면 그대로)
    void insertLike(@Param("postId") Long postId, @Param("memberId") Long memberId);
    void deleteLike(@Param("postId") Long postId, @Param("memberId") Long memberId);
    int countLikes(Long postId);

    // 댓글 (오래된 순, 숨긴 댓글은 빠짐)
    void insertComment(PostCommentDTO comment);
    Optional<PostCommentDTO> selectComment(Long id);
    List<PostCommentDTO> selectComments(@Param("postId") Long postId, @Param("afterId") Long afterId, @Param("limit") int limit);
    void updateComment(@Param("id") Long id, @Param("content") String content);
    void deleteComment(Long id);

    // 신고. 같은 회원이 같은 대상을 이미 신고했으면 0
    int insertReport(PostReportDTO report);
    // 같은 글의 신고를 차례로 처리하기 위한 잠금
    Optional<Long> lockPost(Long postId);
    // 반려하지 않은 신고 수 (commentId 가 null 이면 글 신고)
    int countReports(@Param("postId") Long postId, @Param("commentId") Long commentId);
    void updatePostHidden(@Param("postId") Long postId, @Param("hidden") boolean hidden);
    void updateCommentHidden(@Param("commentId") Long commentId, @Param("hidden") boolean hidden);

    // 관리자
    Optional<PostReportDTO> selectReport(Long id);
    List<PostReportDTO> selectReports(@Param("status") String status, @Param("beforeId") Long beforeId, @Param("limit") int limit);
    // 같은 대상의 신고를 한꺼번에 처리
    void updateReportStatus(@Param("postId") Long postId, @Param("commentId") Long commentId, @Param("status") String status);
}
