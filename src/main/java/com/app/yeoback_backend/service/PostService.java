package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.enumeration.PostCategory;
import com.app.yeoback_backend.common.exception.ApiException;
import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.mapper.FileMapper;
import com.app.yeoback_backend.repository.PlaceDAO;
import com.app.yeoback_backend.repository.PostDAO;
import com.app.yeoback_backend.util.PlaceScorer.PlaceKind;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 자유게시판 — 로그인한 회원이면 누구나 읽고 쓴다. 수정 · 삭제는 글쓴이만
 *  - 분류: 잡담(talk) · 장소 추천(place). 장소와 사진은 둘 다 선택
 *  - 장소는 먼저 POST /api/places 로 저장한 번호(placeId)로 붙이고, 종류(placeKind)도 같이 고른다
 *  - 사진은 글을 만든 뒤 한 장씩 올린다
 */
@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class PostService {
    static final int TITLE_MAX = 60;
    static final int CONTENT_MAX = 2000;
    static final int PHOTO_MAX = 5;
    static final int PAGE_SIZE = 20;
    private static final Set<String> PLACE_KINDS = Arrays.stream(PlaceKind.values())
            .map(k -> k.name().toLowerCase(Locale.ROOT))
            .collect(Collectors.toUnmodifiableSet());

    /** 글 목록 한 쪽. nextBefore 를 before 로 다시 보내면 다음 글들 (마지막이면 null) */
    public record PostPage(List<PostDTO> posts, Long nextBefore) {}

    private final PostDAO postDAO;
    private final PlaceDAO placeDAO;
    private final FileMapper fileMapper;
    private final FileStorageService fileStorageService;

    // ===================== 읽기 =====================

    @Transactional(readOnly = true)
    public PostPage getPosts(Long viewerId, String category, String sort, Long before, Integer size) {
        boolean popular = "popular".equals(sort);
        if (!popular && sort != null && !sort.isBlank() && !"latest".equals(sort)) throw invalid("정렬 방법을 확인해 주세요.");
        PostCategory filter = null;
        if (category != null && !category.isBlank()) {
            filter = PostCategory.getPostCategory(category);
            if (filter == null) throw invalid("글 분류를 확인해 주세요.");
        }
        int limit = size == null ? PAGE_SIZE : Math.max(1, Math.min(PAGE_SIZE, size));
        // 한 개 더 찾아서 다음 쪽이 있는지 본다
        List<PostDTO> found = postDAO.findList(viewerId, filter, popular, before, limit + 1);
        if (found.size() <= limit) return new PostPage(found, null);
        List<PostDTO> page = List.copyOf(found.subList(0, limit));
        return new PostPage(page, page.get(limit - 1).getId());
    }

    @Transactional(readOnly = true)
    public PostDTO getPost(Long postId, Long viewerId) {
        PostDTO post = find(postId, viewerId);
        post.setPhotoIds(postDAO.findPhotoIds(postId));
        return post;
    }

    // ===================== 쓰기 · 수정 · 삭제 =====================

    public PostDTO write(Long memberId, PostDTO request) {
        PostDTO post = new PostDTO();
        post.setMemberId(memberId);
        copyInput(request, post);
        postDAO.save(post);
        return getPost(post.getId(), memberId);
    }

    public PostDTO update(Long postId, Long memberId, PostDTO request) {
        PostDTO post = findMine(postId, memberId);
        copyInput(request, post);
        postDAO.update(post);
        return getPost(postId, memberId);
    }

    /** 사진 연결 → 파일 기록 → 글 → 디스크 순서로 지운다 (좋아요 · 댓글 · 신고는 on delete cascade) */
    public void delete(Long postId, Long memberId) {
        findMine(postId, memberId);
        List<FileDTO> files = postDAO.findFiles(postId);
        for (FileDTO file : files) {
            postDAO.deletePostFile(file.getId());
            fileMapper.deleteById(file.getId());
        }
        postDAO.deleteById(postId);
        files.forEach(fileStorageService::delete);
    }

    // ===================== 사진 =====================

    public Long addPhoto(Long postId, Long memberId, MultipartFile photo) {
        findMine(postId, memberId);
        if (postDAO.findPhotoIds(postId).size() >= PHOTO_MAX) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "too_many", "사진은 " + PHOTO_MAX + "장까지 올릴 수 있어요.");
        }
        FileDTO file = fileStorageService.saveImage(photo);
        try {
            fileMapper.insert(file);
            postDAO.savePostFile(file.getId(), postId);
        } catch (RuntimeException e) {
            fileStorageService.delete(file); // DB 에 못 넣었으면 디스크에 남은 파일도 지운다
            throw e;
        }
        return file.getId();
    }

    public void deletePhoto(Long fileId, Long memberId) {
        Long postId = postDAO.findPostIdByFileId(fileId).orElseThrow(this::photoNotFound);
        findMine(postId, memberId);
        FileDTO file = fileMapper.selectById(fileId).orElseThrow(this::photoNotFound);
        postDAO.deletePostFile(fileId);
        fileMapper.deleteById(fileId);
        fileStorageService.delete(file);
    }

    // ===================== 내부 =====================

    /** 요청에서 글쓴이가 정할 수 있는 값만 확인해서 옮긴다 */
    private void copyInput(PostDTO from, PostDTO to) {
        if (from.getPostCategory() == null) throw invalid("글 분류를 골라 주세요.");
        String title = from.getPostTitle() == null ? "" : from.getPostTitle().strip();
        String content = from.getPostContent() == null ? "" : from.getPostContent().strip();
        if (title.isEmpty()) throw invalid("제목을 적어 주세요.");
        if (title.length() > TITLE_MAX) throw invalid("제목은 " + TITLE_MAX + "자까지 쓸 수 있어요.");
        if (content.isEmpty()) throw invalid("내용을 적어 주세요.");
        if (content.length() > CONTENT_MAX) throw invalid("내용은 " + CONTENT_MAX + "자까지 쓸 수 있어요.");

        Long placeId = from.getPlaceId();
        String kind = null;
        if (placeId != null) {
            if (placeDAO.findById(placeId).isEmpty()) throw invalid("장소를 찾지 못했어요. 다시 골라 주세요.");
            kind = from.getPlaceKind();
            if (kind == null || !PLACE_KINDS.contains(kind)) throw invalid("장소 종류를 골라 주세요.");
        }
        to.setPostCategory(from.getPostCategory());
        to.setPostTitle(title);
        to.setPostContent(content);
        to.setPlaceId(placeId);
        to.setPlaceKind(kind);
    }

    private PostDTO find(Long postId, Long viewerId) {
        return postDAO.findById(postId, viewerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "글을 찾지 못했어요."));
    }

    private PostDTO findMine(Long postId, Long memberId) {
        PostDTO post = find(postId, memberId);
        if (!post.getMemberId().equals(memberId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "forbidden", "내가 쓴 글만 고치거나 지울 수 있어요.");
        }
        return post;
    }

    private ApiException photoNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "사진을 찾지 못했어요.");
    }

    private ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid", message);
    }
}
