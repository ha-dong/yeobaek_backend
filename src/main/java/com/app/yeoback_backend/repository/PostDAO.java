package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.common.enumeration.PostCategory;
import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.dto.PostPlaceDTO;
import com.app.yeoback_backend.mapper.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PostDAO {
    private final PostMapper postMapper;

    // 글 쓰기 (post 에 id 가 채워진다)
    public void save(PostDTO post) {
        postMapper.insert(post);
    }
    // 글 고치기
    public void update(PostDTO post) {
        postMapper.update(post);
    }
    // 글 지우기 (사진 연결을 먼저 지워야 한다)
    public void deleteById(Long id) {
        postMapper.deleteById(id);
    }
    // 글 하나
    public Optional<PostDTO> findById(Long id, Long viewerId) {
        return postMapper.selectById(id, viewerId);
    }
    // 글 목록 (최신순 · 인기순)
    public List<PostDTO> findList(Long viewerId, PostCategory category, boolean popular, Long beforeId, int limit) {
        return postMapper.selectList(viewerId, category, popular, beforeId, limit);
    }

    // 좌표 범위 안의 회원 추천 장소 (추천한 회원이 많은 순)
    public List<PostPlaceDTO> findRecommendedPlaces(double south, double north, double west, double east, int limit) {
        return postMapper.selectRecommendedPlaces(south, north, west, east, limit);
    }

    // 사진
    public void savePostFile(Long fileId, Long postId) {
        postMapper.insertPostFile(fileId, postId);
    }
    public List<Long> findPhotoIds(Long postId) {
        return postMapper.selectPhotoIds(postId);
    }
    public List<FileDTO> findFiles(Long postId) {
        return postMapper.selectFiles(postId);
    }
    public Optional<Long> findPostIdByFileId(Long fileId) {
        return postMapper.selectPostIdByFileId(fileId);
    }
    public void deletePostFile(Long fileId) {
        postMapper.deletePostFile(fileId);
    }
}
