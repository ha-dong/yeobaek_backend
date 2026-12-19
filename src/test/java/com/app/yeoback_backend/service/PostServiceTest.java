package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.PostCategory;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.dto.PlaceDTO;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.mapper.FileMapper;
import com.app.yeoback_backend.repository.PlaceDAO;
import com.app.yeoback_backend.repository.PostDAO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PostServiceTest {
    static final Long ME = 7L, OTHER = 8L;

    PostDAO postDAO = mock(PostDAO.class);
    PlaceDAO placeDAO = mock(PlaceDAO.class);
    FileMapper fileMapper = mock(FileMapper.class);
    FileStorageService storage = mock(FileStorageService.class);
    PostService service = new PostService(postDAO, placeDAO, fileMapper, storage);

    @Test
    void 장소_없이도_쓸_수_있고_글쓴이는_로그인한_회원이다() {
        saveGives(1L);
        PostDTO request = input(PostCategory.TALK, "  제목 ", " 내용 ");
        request.setMemberId(OTHER);      // 요청으로 남의 이름을 쓸 수 없다
        request.setPlaceKind("meal");    // 장소가 없으면 종류도 버린다

        service.write(ME, request);

        ArgumentCaptor<PostDTO> saved = ArgumentCaptor.forClass(PostDTO.class);
        verify(postDAO).save(saved.capture());
        assertThat(saved.getValue().getMemberId()).isEqualTo(ME);
        assertThat(saved.getValue().getPostTitle()).isEqualTo("제목");
        assertThat(saved.getValue().getPostContent()).isEqualTo("내용");
        assertThat(saved.getValue().getPlaceKind()).isNull();
    }

    @Test
    void 장소를_붙이면_있는_장소와_종류가_필요하다() {
        saveGives(1L);
        PostDTO request = input(PostCategory.PLACE, "제목", "내용");
        request.setPlaceId(3L);
        request.setPlaceKind("cafe");
        assertThatThrownBy(() -> service.write(ME, request)).isInstanceOf(ApiException.class).hasMessageContaining("장소를 찾지");

        when(placeDAO.findById(3L)).thenReturn(Optional.of(new PlaceDTO()));
        request.setPlaceKind("bar");
        assertThatThrownBy(() -> service.write(ME, request)).isInstanceOf(ApiException.class).hasMessageContaining("종류");
        verify(postDAO, never()).save(any());

        request.setPlaceKind("cafe");
        service.write(ME, request);
        verify(postDAO).save(any());
    }

    @Test
    void 빈_값과_너무_긴_글은_거절한다() {
        assertThatThrownBy(() -> service.write(ME, input(null, "제목", "내용"))).hasMessageContaining("분류");
        assertThatThrownBy(() -> service.write(ME, input(PostCategory.TALK, "  ", "내용"))).hasMessageContaining("제목");
        assertThatThrownBy(() -> service.write(ME, input(PostCategory.TALK, "제목", null))).hasMessageContaining("내용");
        assertThatThrownBy(() -> service.write(ME, input(PostCategory.TALK, "가".repeat(61), "내용"))).hasMessageContaining("60자");
        assertThatThrownBy(() -> service.write(ME, input(PostCategory.TALK, "제목", "가".repeat(2001)))).hasMessageContaining("2000자");
        verify(postDAO, never()).save(any());
    }

    @Test
    void 남의_글은_고치거나_지우거나_사진을_올릴_수_없다() {
        when(postDAO.findById(1L, ME)).thenReturn(Optional.of(post(1L, OTHER)));
        when(postDAO.findPostIdByFileId(50L)).thenReturn(Optional.of(1L));
        MockMultipartFile photo = new MockMultipartFile("photo", new byte[]{1});

        assertThatThrownBy(() -> service.update(1L, ME, input(PostCategory.TALK, "제목", "내용"))).hasMessageContaining("내가 쓴 글");
        assertThatThrownBy(() -> service.delete(1L, ME)).hasMessageContaining("내가 쓴 글");
        assertThatThrownBy(() -> service.addPhoto(1L, ME, photo)).hasMessageContaining("내가 쓴 글");
        assertThatThrownBy(() -> service.deletePhoto(50L, ME)).hasMessageContaining("내가 쓴 글");
        verify(postDAO, never()).update(any());
        verify(postDAO, never()).deleteById(any());
        verifyNoInteractions(storage, fileMapper);
    }

    @Test
    void 사진은_다섯_장까지이고_기록에_실패하면_파일도_지운다() {
        when(postDAO.findById(1L, ME)).thenReturn(Optional.of(post(1L, ME)));
        MockMultipartFile photo = new MockMultipartFile("photo", new byte[]{1});
        when(postDAO.findPhotoIds(1L)).thenReturn(List.of(1L, 2L, 3L, 4L, 5L));
        assertThatThrownBy(() -> service.addPhoto(1L, ME, photo)).hasMessageContaining("5장");

        when(postDAO.findPhotoIds(1L)).thenReturn(List.of());
        FileDTO file = new FileDTO();
        when(storage.saveImage(photo)).thenReturn(file);
        doThrow(new IllegalStateException("db")).when(fileMapper).insert(file);
        assertThatThrownBy(() -> service.addPhoto(1L, ME, photo)).isInstanceOf(IllegalStateException.class);
        verify(storage).delete(file);
    }

    @Test
    void 글을_지우면_사진_연결과_파일도_지운다() {
        when(postDAO.findById(1L, ME)).thenReturn(Optional.of(post(1L, ME)));
        FileDTO file = new FileDTO();
        file.setId(50L);
        when(postDAO.findFiles(1L)).thenReturn(List.of(file));

        service.delete(1L, ME);

        var order = inOrder(postDAO, fileMapper, storage);
        order.verify(postDAO).deletePostFile(50L);
        order.verify(fileMapper).deleteById(50L);
        order.verify(postDAO).deleteById(1L);
        order.verify(storage).delete(file);
    }

    @Test
    void 목록은_다음_글이_있을_때만_이어_볼_번호를_준다() {
        when(postDAO.findList(ME, PostCategory.PLACE, false, null, 4)).thenReturn(posts(9, 5));
        PostService.PostPage first = service.getPosts(ME, "place", null, null, 3);
        assertThat(first.posts()).extracting(PostDTO::getId).containsExactly(9L, 8L, 7L);
        assertThat(first.nextBefore()).isEqualTo(7L);

        when(postDAO.findList(ME, null, true, 7L, 21)).thenReturn(posts(6, 5));
        assertThat(service.getPosts(ME, "", "popular", 7L, 999).nextBefore()).isNull();
        assertThatThrownBy(() -> service.getPosts(ME, "x", null, null, null)).hasMessageContaining("분류");
        assertThatThrownBy(() -> service.getPosts(ME, null, "x", null, null)).hasMessageContaining("정렬");
    }

    private void saveGives(Long id) {
        doAnswer(i -> {
            i.getArgument(0, PostDTO.class).setId(id);
            return null;
        }).when(postDAO).save(any());
        when(postDAO.findById(id, ME)).thenReturn(Optional.of(post(id, ME)));
    }

    /** from 부터 to 바로 앞까지 거꾸로 (9, 5 → 9 8 7 6) */
    private static List<PostDTO> posts(long from, long to) {
        return LongStream.iterate(from, i -> i > to, i -> i - 1).mapToObj(i -> post(i, ME)).toList();
    }

    private static PostDTO post(Long id, Long memberId) {
        PostDTO p = new PostDTO();
        p.setId(id);
        p.setMemberId(memberId);
        return p;
    }

    private static PostDTO input(PostCategory category, String title, String content) {
        PostDTO p = new PostDTO();
        p.setPostCategory(category);
        p.setPostTitle(title);
        p.setPostContent(content);
        return p;
    }
}
