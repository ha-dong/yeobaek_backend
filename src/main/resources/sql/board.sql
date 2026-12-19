-- =============================================================
-- 자유게시판 테이블 추가 (이미 쓰고 있는 DB 에 한 번만 실행)
--  새로 만드는 DB 는 create.sql 에 들어 있어서 실행하지 않아도 된다
-- =============================================================

begin;

create type post_category as enum ('talk', 'place'); -- 자유게시판 글 분류 (잡담, 장소 추천)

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

commit;
