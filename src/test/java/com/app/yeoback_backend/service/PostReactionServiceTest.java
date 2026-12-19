package com.app.yeoback_backend.service;

import com.app.yeoback_backend.dto.PostCommentDTO;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.dto.PostReportDTO;
import com.app.yeoback_backend.repository.PostDAO;
import com.app.yeoback_backend.repository.PostReactionDAO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

class PostReactionServiceTest {
    static final Long ME = 7L, WRITER = 8L, POST = 1L, COMMENT = 20L;

    PostDAO postDAO = mock(PostDAO.class);
    PostReactionDAO dao = mock(PostReactionDAO.class);
    PostReactionService service = new PostReactionService(postDAO, dao);

    @BeforeEach
    void setUp() {
        PostDTO post = new PostDTO();
        post.setId(POST);
        post.setMemberId(WRITER);
        when(postDAO.findById(POST, null)).thenReturn(Optional.of(post));
        when(dao.lockPost(POST)).thenReturn(Optional.of(POST));
        when(dao.findComment(COMMENT)).thenReturn(Optional.of(comment(COMMENT, WRITER)));
    }

    @Test
    void 좋아요를_누르고_취소한다() {
        when(dao.countLikes(POST)).thenReturn(4, 3);
        assertThat(service.setLike(POST, ME, true)).isEqualTo(new PostReactionService.LikeResult(true, 4));
        assertThat(service.setLike(POST, ME, false)).isEqualTo(new PostReactionService.LikeResult(false, 3));
        verify(dao).saveLike(POST, ME);
        verify(dao).deleteLike(POST, ME);
    }

    @Test
    void 없거나_숨긴_글에는_아무것도_할_수_없다() {
        assertThatThrownBy(() -> service.setLike(99L, ME, true)).hasMessageContaining("찾지 못했어요");
        assertThatThrownBy(() -> service.getComments(99L, null)).hasMessageContaining("찾지 못했어요");
        assertThatThrownBy(() -> service.writeComment(99L, ME, new PostCommentDTO())).hasMessageContaining("찾지 못했어요");
        assertThatThrownBy(() -> service.reportPost(99L, ME, report("spam", null))).hasMessageContaining("찾지 못했어요");
        verifyNoInteractions(dao);
    }

    @Test
    void 댓글은_빈_값과_긴_글을_거절하고_쓴_사람만_지운다() {
        PostCommentDTO c = new PostCommentDTO();
        c.setCommentContent("  ");
        assertThatThrownBy(() -> service.writeComment(POST, ME, c)).hasMessageContaining("적어 주세요");
        c.setCommentContent("가".repeat(501));
        assertThatThrownBy(() -> service.writeComment(POST, ME, c)).hasMessageContaining("500자");
        verify(dao, never()).saveComment(any());

        assertThatThrownBy(() -> service.deleteComment(COMMENT, ME)).hasMessageContaining("내가 쓴 댓글");
        verify(dao, never()).deleteComment(any());
        service.deleteComment(COMMENT, WRITER);
        verify(dao).deleteComment(COMMENT);
    }

    @Test
    void 댓글은_쓴_사람만_고치고_쓸_때와_같은_검사를_한다() {
        PostCommentDTO c = new PostCommentDTO();
        c.setCommentContent("  고친 댓글  ");
        assertThatThrownBy(() -> service.updateComment(COMMENT, ME, c)).hasMessageContaining("내가 쓴 댓글");
        service.updateComment(COMMENT, WRITER, c);
        verify(dao).updateComment(COMMENT, "고친 댓글");

        c.setCommentContent(" ");
        assertThatThrownBy(() -> service.updateComment(COMMENT, WRITER, c)).hasMessageContaining("적어 주세요");
        verify(dao, times(1)).updateComment(any(), any());
    }

    @Test
    void 댓글이_더_있을_때만_이어_볼_번호를_준다() {
        when(dao.findComments(POST, null, 51)).thenReturn(LongStream.rangeClosed(1, 51).mapToObj(i -> comment(i, ME)).toList());
        var page = service.getComments(POST, null);
        assertThat(page.comments()).hasSize(50);
        assertThat(page.nextAfter()).isEqualTo(50L);
    }

    @Test
    void 내_글_신고와_잘못된_이유와_중복_신고를_거절한다() {
        assertThatThrownBy(() -> service.reportPost(POST, WRITER, report("spam", null))).hasMessageContaining("내가 쓴");
        assertThatThrownBy(() -> service.reportPost(POST, ME, report("x", null))).hasMessageContaining("이유");
        assertThatThrownBy(() -> service.reportPost(POST, ME, report("other", " "))).hasMessageContaining("적어 주세요");
        when(dao.saveReport(any())).thenReturn(false);
        assertThatThrownBy(() -> service.reportPost(POST, ME, report("spam", null))).hasMessageContaining("이미 신고");
        verify(dao, never()).setHidden(any(), any(), anyBoolean());
    }

    @Test
    void 세_명이_신고하면_그_대상만_숨긴다() {
        when(dao.saveReport(any())).thenReturn(true);
        when(dao.countReports(POST, null)).thenReturn(2, 3);
        service.reportPost(POST, ME, report("spam", null));
        verify(dao, never()).setHidden(any(), any(), anyBoolean());
        service.reportPost(POST, ME, report("spam", null));
        verify(dao).setHidden(POST, null, true);

        when(dao.countReports(POST, COMMENT)).thenReturn(3);
        service.reportComment(COMMENT, ME, report("abuse", null));
        verify(dao).setHidden(POST, COMMENT, true);
    }

    @Test
    void 관리자가_숨기거나_되살리면_같은_대상의_신고가_함께_처리된다() {
        PostReportDTO r = report("spam", null);
        r.setPostId(POST);
        when(dao.findReport(5L)).thenReturn(Optional.of(r));
        service.review(5L, "restore");
        verify(dao).setHidden(POST, null, false);
        verify(dao).setReportStatus(POST, null, "reject");
        service.review(5L, "hide");
        verify(dao).setHidden(POST, null, true);
        verify(dao).setReportStatus(POST, null, "done");
        assertThatThrownBy(() -> service.review(5L, "x")).hasMessageContaining("처리 방법");
        assertThatThrownBy(() -> service.getReports("x", null)).hasMessageContaining("상태");
    }

    private static PostCommentDTO comment(Long id, Long memberId) {
        PostCommentDTO c = new PostCommentDTO();
        c.setId(id);
        c.setPostId(POST);
        c.setMemberId(memberId);
        return c;
    }

    private static PostReportDTO report(String reason, String content) {
        PostReportDTO r = new PostReportDTO();
        r.setReportReason(reason);
        r.setReportContent(content);
        return r;
    }
}
