package com.app.yeoback_backend.repository;

import com.app.yeoback_backend.dto.AssistantNoteDTO;
import com.app.yeoback_backend.dto.PostDTO;
import com.app.yeoback_backend.dto.PostPlaceDTO;
import com.app.yeoback_backend.dto.TogetherDTO;
import com.app.yeoback_backend.mapper.AssistantMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class AssistantDAO {
    private final AssistantMapper assistantMapper;

    // 도우미가 볼 모임 (참여할 수 있거나 참여 중인 모임)
    public List<TogetherDTO> findGatherings(Long viewerId, int limit) {
        return assistantMapper.selectGatherings(viewerId, limit);
    }
    // 끝난 내 여행과 수첩 기록 (하루에 한 줄)
    public List<AssistantNoteDTO> findNotes(Long memberId, int tripLimit) {
        return assistantMapper.selectNotes(memberId, tripLimit);
    }
    // 낱말로 글 찾기
    public List<PostDTO> searchPosts(Long viewerId, List<String> keywords, int limit) {
        return assistantMapper.searchPosts(viewerId, keywords, limit);
    }
    // 내가 쓴 글
    public List<PostDTO> findMyPosts(Long viewerId, int limit) {
        return assistantMapper.selectMyPosts(viewerId, limit);
    }
    // 회원이 추천한 장소
    public List<PostPlaceDTO> findPlaces(List<String> keywords, int limit) {
        return assistantMapper.selectPlaces(keywords, limit);
    }
}
