package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.dto.PostCommentDTO;
import com.app.yeoback_backend.dto.PostReportDTO;
import com.app.yeoback_backend.mapper.PostReactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PostReactionDAO {
    private final PostReactionMapper mapper;

    // 좋아요
    public void saveLike(Long postId, Long memberId) {
        mapper.insertLike(postId, memberId);
    }
    public void deleteLike(Long postId, Long memberId) {
        mapper.deleteLike(postId, memberId);
    }
    public int countLikes(Long postId) {
        return mapper.countLikes(postId);
    }

    // 댓글
    public void saveComment(PostCommentDTO comment) {
        mapper.insertComment(comment);
    }
    public Optional<PostCommentDTO> findComment(Long id) {
        return mapper.selectComment(id);
    }
    public List<PostCommentDTO> findComments(Long postId, Long afterId, int limit) {
        return mapper.selectComments(postId, afterId, limit);
    }
    public void updateComment(Long id, String content) {
        mapper.updateComment(id, content);
    }
    public void deleteComment(Long id) {
        mapper.deleteComment(id);
    }

    // 신고 (이미 신고한 대상이면 false)
    public boolean saveReport(PostReportDTO report) {
        return mapper.insertReport(report) > 0;
    }
    public Optional<Long> lockPost(Long postId) {
        return mapper.lockPost(postId);
    }
    public int countReports(Long postId, Long commentId) {
        return mapper.countReports(postId, commentId);
    }
    /** commentId 가 있으면 댓글을, 없으면 글을 숨기거나 다시 보이게 한다 */
    public void setHidden(Long postId, Long commentId, boolean hidden) {
        if (commentId == null) mapper.updatePostHidden(postId, hidden);
        else mapper.updateCommentHidden(commentId, hidden);
    }

    // 관리자
    public Optional<PostReportDTO> findReport(Long id) {
        return mapper.selectReport(id);
    }
    public List<PostReportDTO> findReports(String status, Long beforeId, int limit) {
        return mapper.selectReports(status, beforeId, limit);
    }
    public void setReportStatus(Long postId, Long commentId, String status) {
        mapper.updateReportStatus(postId, commentId, status);
    }
}
