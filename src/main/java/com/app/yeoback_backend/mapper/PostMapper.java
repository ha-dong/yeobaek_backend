package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.common.enumeration.PostCategory;
import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.dto.PostPlaceDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PostMapper {
    // 글 쓰기 (id 생성)
    void insert(PostDTO post);
    void update(PostDTO post);
    void deleteById(Long id);
    // 글 하나 (숨긴 글은 없는 것으로). viewerId: 좋아요를 눌렀는지 볼 회원 (필요 없으면 null)
    Optional<PostDTO> selectById(@Param("id") Long id, @Param("viewerId") Long viewerId);
    // 글 목록 (최신순 · popular 면 좋아요 많은 순). beforeId 글 다음부터 limit 개
    List<PostDTO> selectList(@Param("viewerId") Long viewerId, @Param("category") PostCategory category,
                             @Param("popular") boolean popular, @Param("beforeId") Long beforeId, @Param("limit") int limit);

    // 좌표 범위 안에서 회원이 추천한 장소와 추천한 회원 수 (많은 순, 장소 추천 글만 · 숨긴 글 제외)
    List<PostPlaceDTO> selectRecommendedPlaces(@Param("south") double south, @Param("north") double north,
                                               @Param("west") double west, @Param("east") double east,
                                               @Param("limit") int limit);

    // 사진 (tbl_file_post)
    void insertPostFile(@Param("fileId") Long fileId, @Param("postId") Long postId);
    List<Long> selectPhotoIds(Long postId);
    List<FileDTO> selectFiles(Long postId);
    Optional<Long> selectPostIdByFileId(Long fileId);
    void deletePostFile(Long fileId);
}
