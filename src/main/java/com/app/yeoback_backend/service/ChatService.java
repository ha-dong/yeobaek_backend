// [채팅] 채팅 규칙을 지키는 직원 (누가 볼 수 있는지, 무엇을 보낼 수 있는지)
package com.app.yeoback_backend.service; // 이 파일이 들어 있는 폴더(패키지) 이름

import com.app.yeoback_backend.common.exception.ApiException; // 상태코드 + 안내 문구를 화면에 전달하는 예외
import com.app.yeoback_backend.dto.ChatMessageDTO; // 메시지 한 개 양식
import com.app.yeoback_backend.dto.FileDTO; // 채팅 사진 추가
import com.app.yeoback_backend.dto.TogetherDTO; // 모임 한 개 양식
import com.app.yeoback_backend.mapper.FileMapper; // 채팅 사진 추가: tbl_file 기록
import com.app.yeoback_backend.repository.ChatDAO; // 채팅 DB 심부름꾼
import com.app.yeoback_backend.repository.TogetherDAO; // 모임 DB 심부름꾼
import com.app.yeoback_backend.repository.TogetherMemberDAO; // 참여자 DB 심부름꾼
import lombok.RequiredArgsConstructor; // final 칸을 채우는 생성자 자동 생성
import org.springframework.http.HttpStatus; // 400 · 403 · 404 · 409 같은 상태코드 이름표
import org.springframework.stereotype.Service; // Spring 에 "업무 담당 직원" 이라고 등록
import org.springframework.transaction.annotation.Transactional; // DB 작업을 한 묶음으로 (중간에 오류 나면 전부 되돌림)
import org.springframework.web.multipart.MultipartFile; // 채팅 사진 추가

import java.util.List; // 여러 개 묶음

@Service // 업무 담당으로 등록
@RequiredArgsConstructor // 아래 final 칸 3개를 Spring 이 넣어 줌
@Transactional // 이 클래스의 메서드는 전부 한 묶음으로 실행
public class ChatService { // 클래스 시작
    private static final int PAGE_SIZE = 200; // 한 번에 보내 주는 메시지 최대 개수
    private static final int MAX_LENGTH = 300; // 메시지 최대 글자 수 (화면 입력칸 maxLength 와 같게)
    private static final String PHOTO_TEXT = "사진을 보냈어요."; // 채팅 사진 추가: 사진 메세지의 글 (알림 배너 · 종 시트에 보임)

    private final ChatDAO chatDAO; // 채팅 DB
    private final TogetherDAO togetherDAO; // 모임 DB (모임이 있는지, 끝났는지)
    private final TogetherMemberDAO togetherMemberDAO; // 참여자 DB (참여한 사람인지)
    private final ChatEventSender chatEventSender; // //추가 저장한 메시지를 참여자 전원의 개인 함으로 배달 (웹소켓)
    private final FileStorageService fileStorageService; // 채팅 사진 추가: 사진을 폴더에 저장 (프로필 · 모임 사진과 같은 직원)
    private final FileMapper fileMapper; // 채팅 사진 추가: tbl_file 기록

    // 메시지 읽기: 이 사람이 "들어온 시각 이후" 의 메시지만 (그 전 대화는 SQL 에서 아예 빼요)
    @Transactional(readOnly = true) // 읽기만 하는 묶음 (실수로 바꾸는 일이 없게)
    public List<ChatMessageDTO> getMessages(Long togetherId, Long memberId, Long after) { // after = 화면이 이미 가진 마지막 메시지 번호
        findTogether(togetherId); // 없는 모임이면 404
        checkMember(togetherId, memberId); // 참여하지 않은 사람이면 403
        long from = after == null ? 0L : after; // 처음 열 때는 0 → 들어온 뒤의 메시지 전부
        return chatDAO.findVisibleMessages(togetherId, memberId, from, PAGE_SIZE); // 오래된 것 → 최신 순서
    } // 메서드 끝

    // 메시지 보내기 (웹소켓 ChatStompController · REST ChatApiController 둘 다 여기로 옴)
    public ChatMessageDTO send(Long togetherId, Long memberId, String message, String tempId) { // message = 화면 입력칸 글자 · //수정 tempId 추가 = 화면의 임시 말풍선 번호 (REST 면 null)
        TogetherDTO together = findTogether(togetherId); // 없는 모임이면 404
        checkMember(togetherId, memberId); // 참여하지 않은 사람이면 403
        if ("ended".equals(together.getTogetherStatus())) { // 끝난 모임이면
            throw new ApiException(HttpStatus.CONFLICT, "ended", "끝난 모임에는 메시지를 보낼 수 없어요."); // 409 (읽기만 가능)
        } // if 끝
        String text = checkText(message); // 빈 글 · 300자 검사 (메세지 수정과 같이 씀)

        Long chatId = chatDAO.findChatId(togetherId); // 이 모임의 채팅방 번호
        if (chatId == null) { // 채팅 기능을 켜기 전에 만든 모임이라 채팅방이 없으면
            chatDAO.createChat(togetherId); // 지금 만들고
            chatId = chatDAO.findChatId(togetherId); // 번호를 다시 받음
        } // if 끝

        ChatMessageDTO dto = new ChatMessageDTO(); // 빈 메시지 양식
        dto.setChatId(chatId); // 어느 채팅방
        dto.setSenderId(memberId); // 보낸 사람 = 로그인한 사람 (화면이 보낸 번호를 믿지 않음)
        dto.setMessage(text); // 내용
        dto.setMessageType("TEXT"); // 사람이 보낸 말
        chatDAO.saveMessage(dto); // 저장 → dto.id 에 새 번호
        ChatMessageDTO saved = chatDAO.findMessage(dto.getId()).orElse(dto); // //수정 닉네임 · 보낸 시각까지 채워진 모양 (전에는 바로 return)
        chatEventSender.message(togetherId, together.getTogetherTitle(), together.getMemberId(), saved, tempId); // //추가 참여자 전원에게 실시간 배달 (DB 확정 뒤) → 3초 폴링 대신 0초 · //수정 모임 이름도 같이 (대화방 밖 알림 배너 첫 줄) · //수정 [입장 알림] 모임장 번호도 같이
        return saved; // REST 로 보낸 경우 응답으로도 돌려줌
    } // 메서드 끝

    // 채팅 사진 추가: 사진 한 장 보내기 → 저장 후 참여자 전원에게 웹소켓 배달
    public ChatMessageDTO sendPhoto(Long togetherId, Long memberId, MultipartFile file) {
        TogetherDTO together = findTogether(togetherId); // 없는 모임이면 404
        checkMember(togetherId, memberId); // 참여 안 한 사람이면 403
        if ("ended".equals(together.getTogetherStatus())) { // 끝난 모임이면 409
            throw new ApiException(HttpStatus.CONFLICT, "ended", "끝난 모임에는 사진을 보낼 수 없어요.");
        }
        Long chatId = chatDAO.findChatId(togetherId); // 채팅방 번호 (없으면 만듦, send 와 같음)
        if (chatId == null) {
            chatDAO.createChat(togetherId);
            chatId = chatDAO.findChatId(togetherId);
        }

        FileDTO photo = fileStorageService.saveImage(file); // 폴더에 저장 (jpg · png · webp · gif, 5MB 이하만)
        try {
            fileMapper.insert(photo); // tbl_file 기록 → photo.id 에 새 번호
            ChatMessageDTO dto = new ChatMessageDTO();
            dto.setChatId(chatId);
            dto.setSenderId(memberId); // 보낸 사람 = 로그인한 사람
            dto.setMessage(PHOTO_TEXT);
            dto.setMessageType("IMAGE");
            chatDAO.saveMessage(dto); // 메세지 저장 → dto.id
            chatDAO.saveMessageFile(photo.getId(), dto.getId()); // 사진 ↔ 메세지 연결 (tbl_file_chat)
            ChatMessageDTO saved = chatDAO.findMessage(dto.getId()).orElse(dto); // 닉네임 · 시각 · 사진 주소까지 채운 모양
            chatEventSender.message(togetherId, together.getTogetherTitle(), together.getMemberId(), saved, null); // 참여자 전원에게 배달 (DB 확정 뒤)
            return saved;
        } catch (RuntimeException e) {
            fileStorageService.delete(photo); // 실패하면 DB 는 @Transactional 이 되돌리고, 폴더 파일은 직접 지움
            throw e;
        }
    }

    // 채팅 사진 추가: 사진 보기 (참여자이고, 들어온 뒤에 올라온 사진만)
    @Transactional(readOnly = true)
    public FileDTO getPhoto(Long togetherId, Long memberId, Long fileId) {
        checkMember(togetherId, memberId); // 참여 안 한 사람이면 403
        return chatDAO.findVisiblePhoto(togetherId, memberId, fileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "사진을 찾을 수 없어요.")); // 없거나 볼 수 없는 사진
    }

    // 메세지 수정: 내 메세지만 가능, 기존 메세지 덮어쓰기 후 수정된 메세지 돌려줌
    public ChatMessageDTO edit(Long togetherId, Long memberId, Long messageId, String message) {
        TogetherDTO together = findTogether(togetherId); // 없는 모임이면 404
        checkMember(togetherId, memberId); // 참여 안 한 사람이면 403
        if ("ended".equals(together.getTogetherStatus())) { // 끝난 모임은 수정 불가
            throw new ApiException(HttpStatus.CONFLICT, "ended", "끝난 모임의 메시지는 고칠 수 없어요.");
        }
        String text = checkText(message); // 빈 글 · 300자 검사

        ChatMessageDTO origin = chatDAO.findMessage(messageId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "메시지를 찾을 수 없어요."));
        if (!origin.getChatId().equals(chatDAO.findChatId(togetherId))) { // 다른 모임 대화방의 메세지면 404
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "메시지를 찾을 수 없어요.");
        }
        if (!memberId.equals(origin.getSenderId()) || !"TEXT".equals(origin.getMessageType())) { // 남의 메세지 · 입장 안내는 수정 불가
            throw new ApiException(HttpStatus.FORBIDDEN, "not_owner", "내가 보낸 메시지만 고칠 수 있어요.");
        }
        if (text.equals(origin.getMessage())) { // 내용이 같으면 저장 안 함
            return origin;
        }

        chatDAO.updateMessage(messageId, text); // 기존 메세지 덮어쓰기 + 수정 시각 기록
        ChatMessageDTO saved = chatDAO.findMessage(messageId).orElse(origin);
        chatEventSender.edited(togetherId, saved); // 참여자 화면에 수정 메세지 바로 반영 (웹소켓 EDIT)
        return saved;
    }

    // 모임 마감 채팅 막기: 모임 상태가 바뀌면 참여자 대화방에 바로 알림 (TogetherService.changeStatus · endFinished 가 부름)
    public void notifyStatus(Long togetherId, String togetherStatus) {
        chatEventSender.status(togetherId, togetherStatus);
    }

    // 메세지 글 검사 (보내기 · 수정 같이 씀)
    private String checkText(String message) {
        String text = message == null ? "" : message.trim(); // 앞뒤 빈칸 지우기 (null 이면 빈 글자)
        if (text.isEmpty()) { // 아무것도 안 적었으면
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "메시지를 입력해 주세요."); // 400
        }
        if (text.length() > MAX_LENGTH) { // 너무 길면
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid", "메시지는 " + MAX_LENGTH + "자까지 보낼 수 있어요."); // 400
        }
        return text;
    }

    // //추가 "OO님이 들어왔어요." 저장 + 참여자 전원에게 배달 (TogetherService.join 이 부름, 전에는 TogetherService 가 ChatDAO 를 직접 불렀음)
    public void joinNotice(Long togetherId, Long memberId) {
        chatDAO.saveJoinNotice(togetherId, memberId); // 안내 한 줄 저장 (기존 SQL 그대로, 채팅방이 없는 옛 모임이면 저장 안 됨)
        TogetherDTO together = togetherDAO.findById(togetherId).orElse(null); // //추가 [입장 알림] 모임 이름 · 모임장 번호 (참여 처리 중이라 모임은 이미 확인됨, 혹시 없으면 null)
        chatDAO.findLatestNotice(togetherId, memberId) // 방금 저장한 안내를 닉네임 · 시각까지 채워서 다시 읽음
                .ifPresent(notice -> chatEventSender.message(togetherId, // 있으면 배달 (먼저 있던 사람 화면에 바로 "C님이 들어왔어요.")
                        together == null ? null : together.getTogetherTitle(), // //수정 모임 이름
                        together == null ? null : together.getMemberId(), // //추가 [입장 알림] 모임장 번호 → 모임장 화면에 "채팅방에 OO님이 들어오셨습니다." 알림
                        notice, null));
    } // 메서드 끝

    private TogetherDTO findTogether(Long togetherId) { // 모임 찾기 (없으면 404)
        return togetherDAO.findById(togetherId) // DB 에서 찾고
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "모임을 찾을 수 없어요.")); // 없으면 404
    } // 메서드 끝

    private void checkMember(Long togetherId, Long memberId) { // 참여한 사람인지 확인
        if (togetherMemberDAO.findByTogetherIdAndMemberId(togetherId, memberId).isEmpty()) { // 참여 기록이 없으면
            throw new ApiException(HttpStatus.FORBIDDEN, "not_member", "모임 대화는 참여한 사람만 볼 수 있어요."); // 403
        } // if 끝
    } // 메서드 끝
} // 클래스 끝
