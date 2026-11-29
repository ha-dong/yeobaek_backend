select * from tbl_member;
select * from tbl_auth;
select * from tbl_oauth;
select * from tbl_get_together;
select * from tbl_file_together;

alter table tbl_place rename column google_place_id to provider_place_id;                                 -- 구글 전용 칸 → 지도 회사 상관없는 칸 이름으로
alter table tbl_place add column place_provider varchar(20);                                               -- 어느 지도 회사 장소인지 (kakao / google)
update tbl_place set place_provider = 'google';                                                            -- 이미 있던 장소는 구글로 채움
alter table tbl_place alter column place_provider set not null;                                            -- 이제부터 회사는 꼭 적어야 함
alter table tbl_place drop constraint if exists tbl_place_google_place_id_key;                             -- //수정 if exists: 예전 "구글 번호 중복 금지" 규칙이 있으면 삭제, 없으면 넘어감
alter table tbl_place add constraint chk_place_provider check (place_provider in ('kakao', 'google'));     -- 회사 이름은 둘 중 하나만
alter table tbl_place add constraint uq_place_provider unique (place_provider, provider_place_id);          -- 같은 회사의 같은 장소는 한 줄만 → 같은 장소면 같은 번호