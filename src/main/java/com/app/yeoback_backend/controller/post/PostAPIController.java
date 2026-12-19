package com.app.yeoback_backend.controller.post;

import com.app.yeoback_backend.aop.annotation.LogStatus;
import com.app.yeoback_backend.auth.CustomUserDetails;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/** 자유게시판 API — 사진 보기는 GET /api/files/{사진 번호} */
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostAPIController {
    private final PostService postService;

    // 글 목록. category: talk · place, sort: latest(기본) · popular, before: 앞 응답의 nextBefore
    @GetMapping
    @LogStatus
    public ResponseEntity<?> list(@AuthenticationPrincipal CustomUserDetails user,
                                  @RequestParam(required = false) String category,
                                  @RequestParam(required = false) String sort,
                                  @RequestParam(required = false) Long before,
                                  @RequestParam(required = false) Integer size) {
        return ResponseEntity.ok(postService.getPosts(user.getId(), category, sort, before, size));
    }

    // 글 하나
    @GetMapping("/{postId}")
    @LogStatus
    public ResponseEntity<?> detail(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long postId) {
        return ResponseEntity.ok(Map.of("post", postService.getPost(postId, user.getId())));
    }

    // 글 쓰기
    @PostMapping
    @LogStatus
    public ResponseEntity<?> write(@AuthenticationPrincipal CustomUserDetails user, @RequestBody PostDTO request) {
        return ResponseEntity.ok(Map.of("post", postService.write(user.getId(), request)));
    }

    // 글 고치기 (글쓴이만)
    @PutMapping("/{postId}")
    @LogStatus
    public ResponseEntity<?> update(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long postId,
                                    @RequestBody PostDTO request) {
        return ResponseEntity.ok(Map.of("post", postService.update(postId, user.getId(), request)));
    }

    // 글 지우기 (글쓴이만)
    @DeleteMapping("/{postId}")
    @LogStatus
    public ResponseEntity<?> delete(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long postId) {
        postService.delete(postId, user.getId());
        return ResponseEntity.ok(Map.of("message", "글을 지웠어요."));
    }

    // 사진 한 장 올리기 (form-data "photo")
    @PostMapping(value = "/{postId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @LogStatus
    public ResponseEntity<?> addPhoto(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long postId,
                                      @RequestParam("photo") MultipartFile photo) {
        return ResponseEntity.ok(Map.of("photoId", postService.addPhoto(postId, user.getId(), photo)));
    }

    // 사진 지우기 (글쓴이만)
    @DeleteMapping("/photos/{fileId}")
    @LogStatus
    public ResponseEntity<?> deletePhoto(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long fileId) {
        postService.deletePhoto(fileId, user.getId());
        return ResponseEntity.ok(Map.of("message", "사진을 지웠어요."));
    }
}
