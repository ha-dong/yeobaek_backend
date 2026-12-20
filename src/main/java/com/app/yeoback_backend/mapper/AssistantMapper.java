package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.AssistantNoteDTO;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.dto.PostPlaceDTO;
import com.app.yeoback_backend.dto.TogetherDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AssistantMapper {
    // 여백 도우미가 볼 모임: 아직 끝나지 않았고, 자리가 있거나 내가 참여 중인 모임 (시작이 가까운 순)
    List<TogetherDTO> selectGatherings(@Param("viewerId") Long viewerId, @Param("limit") int limit);

    // 끝난 내 여행의 하루하루와 수첩 기록 (최근 여행 tripLimit 개)
    List<AssistantNoteDTO> selectNotes(@Param("memberId") Long memberId, @Param("tripLimit") int tripLimit);

    // 낱말이 제목 · 내용 · 장소에 들어 있는 글 (많이 맞는 순 · 좋아요 순)
    List<PostDTO> searchPosts(@Param("viewerId") Long viewerId, @Param("keywords") List<String> keywords, @Param("limit") int limit);

    // 내가 쓴 글 (최신순)
    List<PostDTO> selectMyPosts(@Param("viewerId") Long viewerId, @Param("limit") int limit);

    // 회원이 추천한 장소 (추천한 회원이 많은 순). keywords 가 있으면 이름 · 주소에 들어 있는 곳만
    List<PostPlaceDTO> selectPlaces(@Param("keywords") List<String> keywords, @Param("limit") int limit);
}
