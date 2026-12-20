--------------------------------------------------
-- 1. ENUM 타입 정의
--------------------------------------------------
create type status as enum ('ACTIVE', 'SUSPENDED', 'WITHDRAWN'); -- 회원 상태 (활성, 정지, 탈퇴)
create type member_role as enum ('admin', 'member'); -- 회원 권한 (관리자, 일반 회원)
create type oauth_provider as enum ('kakao', 'naver', 'google');
create type rel_status as enum ('pending', 'done'); -- 친구 관계 상태 (대기 중, 완료)
create type visibility as enum ('private', 'friends', 'public'); -- 공개 범위 (비공개, 친구만, 공개)
create type companion_status as enum ('pending', 'done', 'reject'); -- 회원 동행 초대 상태 (대기 중, 수락, 거절). 비회원 동행은 null
create type together_purpose as enum ('meal', 'spot'); -- 모임 목적 (식사, 장소/관광)
create type together_area as enum ('near', 'other'); -- 모임 지역 구분 (근처, 기타)
create type together_status as enum ('open', 'close', 'ended'); -- 모임 상태 (모집 중, 모집 마감, 종료)
create type together_role as enum ('host', 'member'); -- 모임 내 역할 (방장, 일반 참여자)
create type report_status as enum ('pending', 'done', 'reject'); -- 신고 처리 상태 (대기 중, 처리 완료, 반려)
create type destination_type as enum ('city', 'country'); -- 목적지 타입 (도시, 국가)
create type trip_category as enum ('domestic', 'overseas'); -- 여행 카테고리 (국내, 해외)
create type trip_status as enum ('write', 'save', 'finish'); -- 여행 상태 (작성 중, 임시 저장, 완료)
create type post_category as enum ('talk', 'place'); -- 자유게시판 글 분류 (잡담, 장소 추천)



--------------------------------------------------
-- 2. 독립 참조 테이블 (부모 테이블이 없는 기본 테이블)
--------------------------------------------------

-- 회원 테이블
create table tbl_member (
                            id bigint generated always as identity primary key,
                            member_email varchar(255) unique,
                            member_phone varchar(15) unique,
                            member_password varchar(255),
                            member_name varchar(10),
                            member_alias varchar(20),
                            member_bio varchar(255),
                            member_status status default 'ACTIVE',      -- (활동: ACTIVE, 휴면: SUSPENDED, 탈퇴: WITHDRAWN)
                            member_login_verified boolean default true,
                            created_datetime timestamp default now(),
                            updated_datetime timestamp default now()
);

-- 장소
create table tbl_place (
                           id bigint generated always as identity primary key,
                           google_place_id varchar(255) unique,
                           kakao_place_id varchar(255) unique,
                           place_name varchar(255) not null,
                           place_address varchar(255) not null,
                           place_lat decimal not null,
                           place_lng decimal not null,
                           created_datetime timestamp default now(),
                           updated_datetime timestamp default now()
);
create index idx_place_lat_lng on tbl_place (place_lat, place_lng); -- 지도 영역 안 모임 찾기 (인연 화면)



-- 이미지 파일
create table tbl_file (
                          id bigint generated always as identity primary key,
                          original_name varchar(255) not null,
                          file_name varchar(255) not null,
                          file_path varchar(255) not null,
                          file_size bigint,
                          created_datetime timestamp default now()
);

-- 여행 목적지 (자기참조 구조)
create table tbl_destination (
                                 id bigint generated always as identity primary key,
                                 destination_name varchar(255) not null,
                                 destination_code varchar(2) not null,         -- 나라 코드 (ISO 3166-1, KR · JP …). 국내 도시는 KR
                                 destination_type destination_type not null,   -- country: 나라 (해외 여행지 · 출발지) / city: 국내 도시 (국내 여행지)
                                 created_datetime timestamp default now(),
                                 constraint uq_destination unique (destination_name, destination_type)
);

-- 여행 취향 (화면: 프로필 > 여행 취향 · 기초 데이터는 이 파일 맨 아래)
create table tbl_preference (
                                id bigint generated always as identity primary key,
                                preference_name varchar(30) not null unique
);

-- 선호 활동 (화면: 프로필 > 여행 키워드 · 기초 데이터는 이 파일 맨 아래)
create table tbl_vibe (
                          id bigint generated always as identity primary key,
                          vibe_name varchar(30) not null unique
);


--------------------------------------------------
-- 3. 회원 연관 테이블 (tbl_member 참조)
--------------------------------------------------

-- Oauth (소셜 로그인 정보)
create table tbl_oauth (
                           id bigint generated always as identity primary key,
                           provider_id varchar(255) unique not null,            -- 공급자 측 고유 사용자 식별자
                           provider oauth_provider not null,                    -- oauth 공급자 (enum: kakao/google/naver)
                           profile_url varchar(255),
                           member_id bigint not null,                           -- fk → tbl_member.id | 연결된 회원
                           created_datetime timestamp not null default now(),
                           updated_datetime timestamp default now(),
                           constraint fk_oauth_member foreign key (member_id)
                               references tbl_member(id)
);

-- 회원 권한 및 정보
create table tbl_auth (
                          id bigint not null primary key,
                          member_role member_role default 'member',     -- (ADMIN, MEMBER)
                          created_datetime timestamp default now(),
                          updated_datetime timestamp default now(),
                          constraint fk_auth_member foreign key (id)
                              references tbl_member(id)
);

-- 회원 개인 설정
create table tbl_member_setting (
                                    id bigint not null primary key,
                                    thema_color varchar(30) default 'sky',      -- 팔레트 id(sky·aqua·blossom·lavender·mint) 또는 직접 고른 #rrggbb
                                    name_visibility visibility default 'private',   -- 실명 공개 범위 (회원 프로필에서 실명을 보여 줄 대상)
                                    phone_visibility visibility default 'private',  -- 연락처 공개 범위
                                    note_auto_save boolean default true,
                                    created_datetime timestamp default now(),
                                    updated_datetime timestamp default now(),
                                    constraint fk_setting_member foreign key (id)
                                        references tbl_member(id) on delete cascade
);

-- 회원이 고른 여행 취향 (여러 개)
create table tbl_member_preference (
                                       member_id bigint not null,
                                       preference_id bigint not null,
                                       created_datetime timestamp default now(),
                                       primary key (member_id, preference_id),
                                       constraint fk_member_preference_member foreign key (member_id)
                                           references tbl_member(id) on delete cascade,
                                       constraint fk_member_preference_preference foreign key (preference_id)
                                           references tbl_preference(id)
);

-- 회원이 고른 여행 키워드 (여러 개)
create table tbl_member_vibe (
                                 member_id bigint not null,
                                 vibe_id bigint not null,
                                 created_datetime timestamp default now(),
                                 primary key (member_id, vibe_id),
                                 constraint fk_member_vibe_member foreign key (member_id)
                                     references tbl_member(id) on delete cascade,
                                 constraint fk_member_vibe_vibe foreign key (vibe_id)
                                     references tbl_vibe(id)
);

-- 친구 신청 목록
create table tbl_member_rel (
                                id bigint generated always as identity primary key,
                                rel_requester_id bigint not null,                  -- 친구 신청한 회원
                                rel_receiver_id bigint not null,                   -- 친구 신청 받은 회원
                                rel_status rel_status not null default 'pending',  -- pending: 신청 중, done: 친구
                                created_datetime timestamp default now(),
                                updated_datetime timestamp default now(),          -- 수락한 시각
                                constraint fk_rel_requester foreign key (rel_requester_id)
                                    references tbl_member(id) on delete cascade,
                                constraint fk_rel_receiver foreign key (rel_receiver_id)
                                    references tbl_member(id) on delete cascade,
                                constraint ck_rel_not_self check (rel_requester_id <> rel_receiver_id)
);
-- 두 회원 사이의 관계는 방향과 상관없이 하나만 (A→B 가 있으면 B→A 도 만들 수 없음, 동시 신청 대비)
create unique index uq_member_rel_pair
    on tbl_member_rel (least(rel_requester_id, rel_receiver_id), greatest(rel_requester_id, rel_receiver_id));


--------------------------------------------------
-- 4. 모임 및 커뮤니티 테이블
--------------------------------------------------

-- 모임 게시글 (tbl_place 참조)
create table tbl_get_together (
                                  id bigint generated always as identity primary key,
                                  place_id bigint,                                      -- 지도에서 고른 장소 (고르기 전에는 null)
                                  place_name varchar(255),                              -- 모임 장소 이름
                                  together_title varchar(255) not null,
                                  together_content text not null,
                                  together_purpose together_purpose default 'spot',     -- (장소/관광: SPOT, 식사: MEAL)
                                  together_area together_area default 'near',           -- (근처: NEAR, 기타: OTHER)
                                  together_max_member int not null,
                                  together_tastes varchar(255),                         -- 모임 여행 취향 (쉼표로 이음, 취향 3개 + 키워드 2개까지, 예: '힐링,디저트,여유로운')
                                  together_start_date timestamp not null,
                                  together_end_date timestamp not null,
                                  together_status together_status default 'open',
                                  created_datetime timestamp default now(),
                                  updated_datetime timestamp default now(),
                                  constraint fk_together_place foreign key (place_id)
                                      references tbl_place(id)
);

-- 모임 참여자 목록 (tbl_get_together, tbl_member 참조)
create table tbl_together_member (
                                     id bigint generated always as identity primary key,
                                     together_id bigint not null,
                                     member_id bigint not null,
                                     together_role together_role not null,
                                     together_guest_member int default 0,
                                     created_datetime timestamp default now(),
                                     constraint fk_together_id foreign key (together_id)
                                         references tbl_get_together(id),
                                     constraint fk_together_member foreign key (member_id)
                                         references tbl_member(id)
);

-- 채팅방 (tbl_get_together 참조)
create table tbl_chat (
                          id bigint generated always as identity primary key,
                          together_id bigint not null,
                          created_datetime timestamp default now(),
                          updated_datetime timestamp default now(),
                          constraint fk_chat_together foreign key (together_id)
                              references tbl_get_together(id)
);

-- 채팅방 인원 목록 (tbl_chat, tbl_member 참조)
create table tbl_chat_member (
                                 id bigint generated always as identity primary key,
                                 chat_id bigint not null,
                                 member_id bigint not null,
                                 joined_at timestamp default now(),
                                 last_read_message_id bigint null,
                                 status varchar(20) default 'JOINED',  -- (참여: JOINED, 나감: LEFT)
                                 created_datetime timestamp default now(),
                                 constraint fk_chat_member_chat foreign key (chat_id)
                                     references tbl_chat(id),
                                 constraint fk_chat_member_member foreign key (member_id)
                                     references tbl_member(id)
);

-- 메시지 (tbl_chat, tbl_member 참조)
create table tbl_chat_message (
                                  id bigint generated always as identity primary key,
                                  chat_id bigint not null,
                                  sender_id bigint not null,
                                  message text not null,
                                  message_type varchar(20) default 'TEXT',   -- 메시지 타입 (TEXT, IMAGE, NOTICE)
                                  created_datetime timestamp default now(),
                                  updated_datetime timestamp,                -- 메세지 수정 시각 (수정 안 했으면 null)
                                  constraint fk_chat_message_chat foreign key (chat_id)
                                      references tbl_chat(id),
                                  constraint fk_chat_message_sender foreign key (sender_id)
                                      references tbl_member(id)
);


--------------------------------------------------
-- 5. 여행 및 일정 관련 테이블
--------------------------------------------------

-- 여행 (tbl_member, tbl_destination 참조)
create table tbl_trip (
                          id bigint generated always as identity primary key,
                          member_id bigint not null,
                          destination_id bigint not null,
                          departure_id bigint not null,
                          trip_category trip_category not null,
                          trip_title varchar(255) not null,
                          trip_start_date timestamp not null,
                          trip_end_date timestamp not null,
                          trip_status trip_status default 'write',
                          created_datetime timestamp default now(),
                          updated_datetime timestamp default now(),
                          constraint fk_trip_member foreign key (member_id)
                              references tbl_member(id),
                          constraint fk_trip_destination foreign key (destination_id)
                              references tbl_destination(id),
                          constraint fk_trip_departure foreign key (departure_id)
                              references tbl_destination(id)
);

-- 여행 날짜 (tbl_trip 참조)
create table tbl_trip_day (
                              id bigint generated always as identity primary key,
                              trip_id bigint not null,
                              trip_day timestamp not null,
                              trip_day_title varchar(255),
                              created_datetime timestamp default now(),
                              updated_datetime timestamp default now(),
                              constraint fk_day_trip foreign key (trip_id)
                                  references tbl_trip(id)
);

-- 여행 세부일정 (tbl_trip_day, tbl_member, tbl_place 참조)
create table tbl_schedule (
                              id bigint generated always as identity primary key,
                              trip_day_id bigint not null,
                              member_id bigint not null,
                              place_id bigint,
                              schedule_title varchar(255) not null,
                              schedule_start_time timestamp not null,
                              schedule_memo varchar(255),
                              schedule_ai_source boolean default false,
                              created_datetime timestamp default now(),
                              updated_datetime timestamp default now(),
                              constraint fk_schedule_trip_day foreign key (trip_day_id)
                                  references tbl_trip_day(id),
                              constraint fk_schedule_member foreign key (member_id)
                                  references tbl_member(id),
                              constraint fk_schedule_place foreign key (place_id)
                                  references tbl_place(id)
);

-- 수첩 하루 기록 (tbl_trip_day, tbl_member 참조)
--  여행이 끝나 수첩에 저장될 때 날짜마다 한 줄씩 만든다 (NoteService). 회원마다 하루에 한 줄
create table tbl_trip_note (
                               id bigint generated always as identity primary key,
                               trip_day_id bigint not null,
                               member_id bigint not null,
                               note_title varchar(255) not null,               -- 그날 제목 (없으면 "부산의 2일차")
                               note_sentence varchar(255),                     -- 오늘의 한 문장 (화면은 120자까지)
                               created_datetime timestamp default now(),
                               updated_datetime timestamp default now(),
                               constraint fk_note_trip_day foreign key (trip_day_id)
                                   references tbl_trip_day(id),
                               constraint fk_note_member foreign key (member_id)
                                   references tbl_member(id),
                               constraint uq_note_day_member unique (trip_day_id, member_id)
);

-- 수첩 방문 기록: 그날 일정 중 다녀온 곳 (tbl_trip_note, tbl_schedule 참조)
create table tbl_trip_note_visit (
                                     note_id bigint not null,
                                     schedule_id bigint not null,
                                     created_datetime timestamp default now(),
                                     primary key (note_id, schedule_id),
                                     constraint fk_visit_note foreign key (note_id)
                                         references tbl_trip_note(id) on delete cascade,
                                     constraint fk_visit_schedule foreign key (schedule_id)
                                         references tbl_schedule(id) on delete cascade
);

-- 동행 인원 정보 (tbl_trip, tbl_member 참조)
create table tbl_trip_companion (
                                    id bigint generated always as identity primary key,
                                    trip_id bigint not null,
                                    member_id bigint,                                 -- 여백 회원이면 회원 id, 비회원이면 null
                                    companion_name varchar(20),                       -- 비회원 이름 (회원은 닉네임을 쓰므로 비어도 됨)
                                    companion_contact varchar(20),
                                    companion_relation varchar(10),                   -- 화면의 관계 드롭다운 값 (친구 · 가족 · 연인 · 동료 · 기타, '선택 안 함'은 null)
                                    companion_status companion_status,                -- 회원 초대 상태 (회원: 처음 pending, 비회원: null)
                                    created_datetime timestamp default now(),
                                    constraint fk_companion_trip foreign key (trip_id)
                                        references tbl_trip(id),
                                    constraint fk_companion_member foreign key (member_id)
                                        references tbl_member(id),
                                    constraint ck_companion_who check (member_id is not null or companion_name is not null),
                                    constraint uq_companion_member unique (trip_id, member_id)  -- member_id 가 null 인 비회원은 여러 명 가능
);


--------------------------------------------------
-- 6. 시스템 관리 및 기타 테이블
--------------------------------------------------

-- 자유게시판 글 (tbl_member, tbl_place 참조). 장소 · 사진은 선택
create table tbl_post (
                          id bigint generated always as identity primary key,
                          member_id bigint not null,
                          post_category post_category not null,           -- talk: 잡담 / place: 장소 추천
                          post_title varchar(60) not null,
                          post_content varchar(2000) not null,
                          place_id bigint,                                -- 붙인 장소 (없으면 null)
                          place_kind varchar(10),                         -- 장소 종류 (AI 추천 점수에 쓰는 PlaceScorer.PlaceKind 와 같은 값)
                          post_hidden boolean not null default false,     -- 신고로 숨긴 글
                          created_datetime timestamp default now(),
                          updated_datetime timestamp default now(),
                          constraint fk_post_member foreign key (member_id)
                              references tbl_member(id),
                          constraint fk_post_place foreign key (place_id)
                              references tbl_place(id),
                          constraint ck_post_place_kind check (place_kind in ('meal', 'cafe', 'sight', 'culture', 'shopping', 'other')),
                          constraint ck_post_place check ((place_id is null) = (place_kind is null))
);
create index idx_post_place on tbl_post (place_id) where place_id is not null; -- 장소별 추천 글 찾기

-- 게시판 좋아요 (tbl_post, tbl_member 참조). 한 회원이 글마다 한 번
create table tbl_post_like (
                               post_id bigint not null,
                               member_id bigint not null,
                               created_datetime timestamp default now(),
                               constraint pk_post_like primary key (post_id, member_id),
                               constraint fk_post_like_post foreign key (post_id)
                                   references tbl_post(id) on delete cascade,
                               constraint fk_post_like_member foreign key (member_id)
                                   references tbl_member(id) on delete cascade
);

-- 게시판 댓글 (tbl_post, tbl_member 참조)
create table tbl_post_comment (
                                  id bigint generated always as identity primary key,
                                  post_id bigint not null,
                                  member_id bigint not null,
                                  comment_content varchar(500) not null,
                                  comment_hidden boolean not null default false, -- 신고로 숨긴 댓글
                                  created_datetime timestamp default now(),
                                  constraint fk_post_comment_post foreign key (post_id)
                                      references tbl_post(id) on delete cascade,
                                  constraint fk_post_comment_member foreign key (member_id)
                                      references tbl_member(id)
);
create index idx_post_comment on tbl_post_comment (post_id, id);

-- 게시판 글 · 댓글 신고 (tbl_post, tbl_post_comment, tbl_member 참조). 회원 신고는 tbl_report
create table tbl_post_report (
                                 id bigint generated always as identity primary key,
                                 reporter_id bigint not null,
                                 post_id bigint not null,
                                 comment_id bigint,                          -- 댓글 신고일 때만 (글 신고면 null)
                                 report_reason varchar(20) not null,
                                 report_content varchar(300),
                                 report_status report_status not null default 'pending',
                                 created_datetime timestamp default now(),
                                 updated_datetime timestamp default now(),
                                 constraint fk_post_report_reporter foreign key (reporter_id)
                                     references tbl_member(id),
                                 constraint fk_post_report_post foreign key (post_id)
                                     references tbl_post(id) on delete cascade,
                                 constraint fk_post_report_comment foreign key (comment_id)
                                     references tbl_post_comment(id) on delete cascade,
                                 constraint ck_post_report_reason check (report_reason in ('spam', 'abuse', 'sexual', 'privacy', 'fake', 'other'))
);
-- 같은 글 · 댓글은 한 회원이 한 번만 신고
create unique index uq_post_report_post on tbl_post_report (post_id, reporter_id) where comment_id is null;
create unique index uq_post_report_comment on tbl_post_report (comment_id, reporter_id) where comment_id is not null;

-- 신고 (tbl_member 참조)
create table tbl_report (
                            id bigint generated always as identity primary key,
                            reporter_id bigint not null,
                            target_id bigint not null,
                            report_reason varchar(255) not null,
                            report_content text,
                            report_status report_status default 'pending',
                            created_datetime timestamp default now(),
                            updated_datetime timestamp default now(),
                            constraint fk_report_reporter foreign key (reporter_id)
                                references tbl_member(id),
                            constraint fk_report_target foreign key (target_id)
                                references tbl_member(id)
);


--------------------------------------------------
-- 7. 이미지 조인 테이블 (tbl_file 참조)
--------------------------------------------------

-- 유저 프로필 이미지 (tbl_file, tbl_member 참조)
create table tbl_file_member (
                                 id bigint not null primary key,
                                 member_id bigint not null,
                                 constraint fk_file_member_file foreign key (id)
                                     references tbl_file(id),
                                 constraint fk_file_member foreign key (member_id)
                                     references tbl_member(id)
);

-- 여행 이미지 (tbl_file, tbl_trip 참조)
create table tbl_file_trip (
                               id bigint not null primary key,
                               trip_id bigint not null,
                               constraint fk_file_trip_file foreign key (id)
                                   references tbl_file(id),
                               constraint fk_file_trip foreign key (trip_id)
                                   references tbl_trip(id)
);

-- 모임 사진 (tbl_file, tbl_get_together 참조)
create table tbl_file_together (
                                   id bigint not null primary key,
                                   together_id bigint not null,
                                   constraint fk_file_together_file foreign key (id)
                                       references tbl_file(id),
                                   constraint fk_file_together foreign key (together_id)
                                       references tbl_get_together(id)
);

-- 게시판 글 사진 (tbl_file, tbl_post 참조)
create table tbl_file_post (
                               id bigint not null primary key,
                               post_id bigint not null,
                               constraint fk_file_post_file foreign key (id)
                                   references tbl_file(id),
                               constraint fk_file_post foreign key (post_id)
                                   references tbl_post(id)
);
create index idx_file_post on tbl_file_post (post_id);

-- 수첩 사진 (tbl_file, tbl_trip_note 참조)
create table tbl_file_note (
                               id bigint not null primary key,
                               note_id bigint not null,
                               constraint fk_file_note_file foreign key (id)
                                   references tbl_file(id),
                               constraint fk_file_note foreign key (note_id)
                                   references tbl_trip_note(id)
);

-- 채팅 사진 (tbl_file, tbl_chat_message 참조) // 채팅 사진 추가
create table tbl_file_chat (
                               id bigint not null primary key,          -- 사진 번호 (tbl_file.id 와 같음)
                               message_id bigint not null,              -- 이 사진을 담은 메세지 (tbl_chat_message.id)
                               constraint fk_file_chat_file foreign key (id)
                                   references tbl_file(id),
                               constraint fk_file_chat_message foreign key (message_id)
                                   references tbl_chat_message(id)
);
create index idx_file_chat_message on tbl_file_chat (message_id);

--------------------------------------------------
-- 8. 기초 데이터
--------------------------------------------------

-- 여행 취향 · 여행 키워드 (모임 취향 13개와 같은 값)
--  프론트 lib/tastes.ts (TASTE_ACTIVITIES · TASTE_MOODS) · 백엔드 TogetherService.TASTES 와 같은 값, 같은 순서
--  회원 · 모임 모두 취향 3개 · 키워드 2개까지 고름 (화면에서 막음)
insert into tbl_preference (preference_name) values
                                                 ('힐링'), ('풍경'), ('자연'), ('먹거리'), ('디저트'), ('쇼핑'), ('로컬'), ('활동'), ('캠핑');

-- 화면 이름: 여유로운 → 여유, 무계획의 → 즉흥, 계획적인 → 계획 (DB 에는 왼쪽 값 그대로)
insert into tbl_vibe (vibe_name) values
                                     ('여유로운'), ('활기찬'), ('무계획의'), ('계획적인');

-- 여행지 기본 데이터
--  해외 여행 = 나라 (country), 국내 여행 = 도시 (city, 나라 코드 KR). 출발지는 나라만 고른다.
--  프론트는 GET /api/destinations 로 받아서 쓰므로 id 순서에 기대지 않는다.
insert into tbl_destination (destination_name, destination_code, destination_type) values
                                                                                       ('대한민국', 'KR', 'country'), ('일본', 'JP', 'country'), ('베트남', 'VN', 'country'), ('대만', 'TW', 'country'),
                                                                                       ('태국', 'TH', 'country'), ('프랑스', 'FR', 'country'), ('미국', 'US', 'country'), ('중국', 'CN', 'country'),
                                                                                       ('기타', 'ZZ', 'country');  -- 출발지 '기타' (ZZ: 정해지지 않은 나라)

insert into tbl_destination (destination_name, destination_code, destination_type) values
                                                                                       ('서울', 'KR', 'city'), ('부산', 'KR', 'city'), ('제주', 'KR', 'city'), ('강릉', 'KR', 'city'),
                                                                                       ('경주', 'KR', 'city'), ('여수', 'KR', 'city');


--------------------------------------------------
-- 9. 예전 DB 업데이트 (예전 create.sql 로 만든 DB 는 이 칸만 골라 실행)
--  새 DB 는 위에 이미 다 있어서 같이 실행돼도 아무것도 안 바뀜 (if not exists) · 여러 번 실행해도 같음
--  예전 add_together_tastes.sql · add_chat_message_edit.sql · add_chat_photo.sql 을 합침
--  취향 13개로 맞추기는 회원이 고른 값을 옮기고 지워서 unify_tastes.sql 로 따로 둠
--------------------------------------------------

-- 모임 여행 취향 칸
alter table tbl_get_together add column if not exists together_tastes varchar(255);

-- 메세지 수정 시각
alter table tbl_chat_message add column if not exists updated_datetime timestamp;

-- 채팅 사진
create table if not exists tbl_file_chat (
                                             id bigint not null primary key,
                                             message_id bigint not null,
                                             constraint fk_file_chat_file foreign key (id)
                                                 references tbl_file(id),
                                             constraint fk_file_chat_message foreign key (message_id)
                                                 references tbl_chat_message(id)
);
create index if not exists idx_file_chat_message on tbl_file_chat (message_id);
