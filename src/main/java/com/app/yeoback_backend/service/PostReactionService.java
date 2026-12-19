package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.PostCommentDTO;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.dto.PostReportDTO;
import com.app.yeoback_backend.repository.PostDAO;
import com.app.yeoback_backend.repository.PostReactionDAO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 자유게시판 좋아요 · 댓글 · 신고
 *  - 좋아요는 한 회원이 글마다 한 번
 *  - 신고도 한 회원이 대상(글 · 댓글)마다 한 번. 서로 다른 3명이 신고하면 자동으로 숨기고 관리자가 확인한다
 *  - 관리자가 되살리면 그때까지의 신고는 반려로 바뀌어 세지 않는다
 */
@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class PostReactionService {
    static final int COMMENT_MAX = 500;
    static final int REPORT_CONTENT_MAX = 300;
    static final int COMMENT_PAGE = 50;
    static final int REPORT_PAGE = 50;
    static final int HIDE_COUNT = 3;
    private static final Set<String> REASONS = Set.of("spam", "abuse", "sexual", "privacy", "fake", "other");
    private static final Set<String> STATUSES = Set.of("pending", "done", "reject");

    public record LikeResult(boolean liked, int likeCount) {}
    /** nextAfter 를 after 로 다시 보내면 다음 댓글들 (마지막이면 null) */
    public record CommentPage(List<PostCommentDTO> comments, Long nextAfter) {}
    public record ReportPage(List<PostReportDTO> reports, Long nextBefore) {}

    private final PostDAO postDAO;
    private final PostReactionDAO reactionDAO;

    // ===================== 좋아요 =====================

    public LikeResult setLike(Long postId, Long memberId, boolean like) {
        findPost(postId);
        if (like) reactionDAO.saveLike(postId, memberId);
        else reactionDAO.deleteLike(postId, memberId);
        return new LikeResult(like, reactionDAO.countLikes(postId));
    }

    // ===================== 댓글 =====================

    @Transactional(readOnly = true)
    public CommentPage getComments(Long postId, Long after) {
        findPost(postId);
        List<PostCommentDTO> found = reactionDAO.findComments(postId, after, COMMENT_PAGE + 1);
        if (found.size() <= COMMENT_PAGE) return new CommentPage(found, null);
        List<PostCommentDTO> page = List.copyOf(found.subList(0, COMMENT_PAGE));
        return new CommentPage(page, page.get(COMMENT_PAGE - 1).getId());
    }

    public PostCommentDTO writeComment(Long postId, Long memberId, PostCommentDTO request) {
        findPost(postId);
        String content = cleanContent(request);
        PostCommentDTO comment = new PostCommentDTO();
        comment.setPostId(postId);
        comment.setMemberId(memberId);
        comment.setCommentContent(content);
        reactionDAO.saveComment(comment);
        return findComment(comment.getId());
    }

    public PostCommentDTO updateComment(Long commentId, Long memberId, PostCommentDTO request) {
        if (!findComment(commentId).getMemberId().equals(memberId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "내가 쓴 댓글만 고칠 수 있어요.");
        }
        reactionDAO.updateComment(commentId, cleanContent(request));
        return findComment(commentId);
    }

    public void deleteComment(Long commentId, Long memberId) {
        if (!findComment(commentId).getMemberId().equals(memberId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "내가 쓴 댓글만 지울 수 있어요.");
        }
        reactionDAO.deleteComment(commentId);
    }

    private String cleanContent(PostCommentDTO request) {
        String content = request.getCommentContent() == null ? "" : request.getCommentContent().strip();
        if (content.isEmpty()) throw invalid("댓글을 적어 주세요.");
        if (content.length() > COMMENT_MAX) throw invalid("댓글은 " + COMMENT_MAX + "자까지 쓸 수 있어요.");
        return content;
    }

    // ===================== 신고 =====================

    public void reportPost(Long postId, Long memberId, PostReportDTO request) {
        report(postId, null, findPost(postId).getMemberId(), memberId, request);
    }

    public void reportComment(Long commentId, Long memberId, PostReportDTO request) {
        PostCommentDTO comment = findComment(commentId);
        findPost(comment.getPostId());
        report(comment.getPostId(), commentId, comment.getMemberId(), memberId, request);
    }

    private void report(Long postId, Long commentId, Long writerId, Long memberId, PostReportDTO request) {
        if (writerId.equals(memberId)) throw invalid("내가 쓴 글이나 댓글은 신고할 수 없어요.");
        String reason = request.getReportReason();
        if (reason == null || !REASONS.contains(reason)) throw invalid("신고 이유를 골라 주세요.");
        String content = request.getReportContent() == null ? "" : request.getReportContent().strip();
        if (content.length() > REPORT_CONTENT_MAX) throw invalid("자세한 내용은 " + REPORT_CONTENT_MAX + "자까지 쓸 수 있어요.");
        if (reason.equals("other") && content.isEmpty()) throw invalid("어떤 점이 문제인지 적어 주세요.");

        // 여러 명이 동시에 신고해도 정확히 세도록 글을 잠그고 차례로 처리한다
        reactionDAO.lockPost(postId).orElseThrow(this::postNotFound);

        PostReportDTO report = new PostReportDTO();
        report.setReporterId(memberId);
        report.setPostId(postId);
        report.setCommentId(commentId);
        report.setReportReason(reason);
        report.setReportContent(content.isEmpty() ? null : content);
        if (!reactionDAO.saveReport(report)) {
            throw new ApiException(HttpStatus.CONFLICT, "duplicate", "이미 신고했어요. 관리자가 확인할게요.");
        }
        if (reactionDAO.countReports(postId, commentId) >= HIDE_COUNT) {
            reactionDAO.setHidden(postId, commentId, true);
        }
    }

    // ===================== 관리자 =====================

    @Transactional(readOnly = true)
    public ReportPage getReports(String status, Long before) {
        if (!STATUSES.contains(status)) throw invalid("신고 상태를 확인해 주세요.");
        List<PostReportDTO> found = reactionDAO.findReports(status, before, REPORT_PAGE + 1);
        if (found.size() <= REPORT_PAGE) return new ReportPage(found, null);
        List<PostReportDTO> page = List.copyOf(found.subList(0, REPORT_PAGE));
        return new ReportPage(page, page.get(REPORT_PAGE - 1).getId());
    }

    /** hide: 숨기고 처리 완료 / restore: 다시 보이게 하고 반려. 같은 대상의 신고를 한꺼번에 처리한다 */
    public PostReportDTO review(Long reportId, String action) {
        boolean hide = "hide".equals(action);
        if (!hide && !"restore".equals(action)) throw invalid("처리 방법을 확인해 주세요.");
        PostReportDTO report = findReport(reportId);
        reactionDAO.lockPost(report.getPostId()).orElseThrow(this::postNotFound);
        reactionDAO.setHidden(report.getPostId(), report.getCommentId(), hide);
        reactionDAO.setReportStatus(report.getPostId(), report.getCommentId(), hide ? "done" : "reject");
        return findReport(reportId);
    }

    // ===================== 내부 =====================

    private PostDTO findPost(Long postId) {
        return postDAO.findById(postId, null).orElseThrow(this::postNotFound);
    }

    private PostCommentDTO findComment(Long commentId) {
        return reactionDAO.findComment(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "댓글을 찾지 못했어요."));
    }

    private PostReportDTO findReport(Long reportId) {
        return reactionDAO.findReport(reportId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "신고를 찾지 못했어요."));
    }

    private ApiException postNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "글을 찾지 못했어요.");
    }

    private ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid", message);
    }
}
