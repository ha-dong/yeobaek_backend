-- 취향 통일: 이미 만들어 둔 DB 의 취향 목록을 13개로 맞추는 SQL (한 번만 실행 · 두 번 실행해도 결과 같음)
--  create.sql 로 DB 를 새로 만들면 이미 13개라서 실행하지 않아도 돼요.
--  하는 일: ① 새 취향 2개(먹거리 · 활동) 추가 ② 회원이 고른 옛 취향 · 키워드를 새 취향으로 옮김
--           ③ 쓰지 않는 옛 취향 · 키워드 삭제 ④ 모임 취향의 축제 · 조용한 정리
begin;

-- ① 새 취향
insert into tbl_preference (preference_name) values ('먹거리'), ('활동')
on conflict (preference_name) do nothing;

-- ② 옛 값 → 새 값 표 (from_kind: 옛 값이 취향(p)인지 키워드(v)인지, to_kind: 옮길 곳)
create temp table taste_map (from_kind char(1), from_name varchar(30), to_kind char(1), to_name varchar(30)) on commit drop;
insert into taste_map values
    ('p', '식도락', 'p', '먹거리'),
    ('p', '물멍', 'p', '힐링'), ('p', '휴양', 'p', '힐링'), ('p', '호캉스', 'p', '힐링'),
    ('p', '카페', 'p', '디저트'),
    ('p', '사진', 'p', '풍경'),
    ('p', '기념품', 'p', '쇼핑'), ('p', '팝업', 'p', '쇼핑'),
    ('p', '어드벤처', 'p', '활동'),
    ('v', '회복되는', 'p', '힐링'), ('v', '로컬적인', 'p', '로컬'), ('v', '체험하는', 'p', '활동'),
    ('v', '평온한', 'v', '여유로운'), ('v', '평화로운', 'v', '여유로운'), ('v', '조용한', 'v', '여유로운'), ('v', '나즈막한', 'v', '여유로운'),
    ('v', '활발한', 'v', '활기찬'), ('v', '재밌는', 'v', '활기찬'),
    ('v', '체계적인', 'v', '계획적인');
--  짝이 없어 지워지는 값: 취향 축제 · 공연 · 가성비 · 숙소 · 가족 · 커플 · 친구 · 나홀로, 키워드 가벼운

-- 옮겨 넣기 (이미 고른 값이면 건너뜀)
insert into tbl_member_preference (member_id, preference_id)
select mp.member_id, np.id
from tbl_member_preference mp
join tbl_preference op on op.id = mp.preference_id
join taste_map m on m.from_kind = 'p' and m.from_name = op.preference_name and m.to_kind = 'p'
join tbl_preference np on np.preference_name = m.to_name
on conflict do nothing;

insert into tbl_member_preference (member_id, preference_id)
select mv.member_id, np.id
from tbl_member_vibe mv
join tbl_vibe ov on ov.id = mv.vibe_id
join taste_map m on m.from_kind = 'v' and m.from_name = ov.vibe_name and m.to_kind = 'p'
join tbl_preference np on np.preference_name = m.to_name
on conflict do nothing;

insert into tbl_member_vibe (member_id, vibe_id)
select mv.member_id, nv.id
from tbl_member_vibe mv
join tbl_vibe ov on ov.id = mv.vibe_id
join taste_map m on m.from_kind = 'v' and m.from_name = ov.vibe_name and m.to_kind = 'v'
join tbl_vibe nv on nv.vibe_name = m.to_name
on conflict do nothing;

-- ③ 13개에 없는 옛 값 삭제 (회원이 고른 기록 먼저 → 목록)
delete from tbl_member_preference mp using tbl_preference p
where p.id = mp.preference_id
  and p.preference_name not in ('힐링', '풍경', '자연', '먹거리', '디저트', '쇼핑', '로컬', '활동', '캠핑');
delete from tbl_preference
where preference_name not in ('힐링', '풍경', '자연', '먹거리', '디저트', '쇼핑', '로컬', '활동', '캠핑');

delete from tbl_member_vibe mv using tbl_vibe v
where v.id = mv.vibe_id
  and v.vibe_name not in ('여유로운', '활기찬', '무계획의', '계획적인');
delete from tbl_vibe
where vibe_name not in ('여유로운', '활기찬', '무계획의', '계획적인');

-- ④ 모임 취향 (쉼표로 이은 글자): 조용한 → 여유로운, 축제는 뺌, 겹치면 하나만 (순서 유지)
update tbl_get_together g
set together_tastes = (
    select nullif(string_agg(t, ',' order by first_pos), '')
    from (
        select t, min(pos) as first_pos
        from (
            select case trim(x.t) when '조용한' then '여유로운' else trim(x.t) end as t, x.pos
            from unnest(string_to_array(g.together_tastes, ',')) with ordinality as x(t, pos)
        ) mapped
        where t <> '' and t <> '축제'
        group by t
    ) uniq
)
where together_tastes ~ '(축제|조용한)';

commit;
