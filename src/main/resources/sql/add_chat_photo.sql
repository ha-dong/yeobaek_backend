-- 채팅 사진 추가: 기존 DB 에 채팅 사진 표 추가 (한 번만 실행, create.sql 로 새로 만든 DB 는 필요 없음)
create table if not exists tbl_file_chat (
    id bigint not null primary key,          -- 사진 번호 (tbl_file.id 와 같음)
    message_id bigint not null,              -- 이 사진을 담은 메세지 (tbl_chat_message.id)
    constraint fk_file_chat_file foreign key (id) references tbl_file(id),
    constraint fk_file_chat_message foreign key (message_id) references tbl_chat_message(id)
);
create index if not exists idx_file_chat_message on tbl_file_chat (message_id);
