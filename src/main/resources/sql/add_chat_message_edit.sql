-- 메세지 수정 추가: 기존 DB 에 수정 시각 칸 추가 (한 번만 실행, create.sql 로 새로 만든 DB 는 필요 없음)
alter table tbl_chat_message add column if not exists updated_datetime timestamp;
