-- =============================================================
-- 모임 더미 데이터 20개 (create.sql · dummy_member.sql 실행 뒤에 실행)
--  · 모임장 · 참여자는 dummy_member.sql 의 회원 (이메일로 연결, ACTIVE 회원만)
--  · 지도에서 장소를 고른 모임 16개 (국내 14 · 해외 2) + 장소 미정 모임 4개
--  · 날짜는 실행한 날 기준 1~9일 뒤라서 바로 인연 화면에 보인다
--    (끝 시간이 지나면 스케줄러가 ended 로 바꿔 지도에서 빠진다 → 다시 보고 싶으면 다시 실행)
--  · 모집 마감(close) 2개 포함 (지도에서 흐리게 보인다)
--  · 모든 행을 한 문장(CTE)으로 넣어서, 이미 있는 모임 · 장소와 섞이지 않는다
-- =============================================================

begin;

with
-- 1. 모임 장소 (tbl_place). 구글/카카오 장소 id 는 비워 둔다 (지도에서 직접 고른 장소와 같은 모양)
place as (
    insert into tbl_place (place_name, place_address, place_lat, place_lng) values
        ('홍대입구역 9번 출구',      '서울 마포구 양화로 160',                     37.5574, 126.9245),
        ('성수 연무장길',            '서울 성동구 연무장길 41',                    37.5426, 127.0560),
        ('경복궁 광화문',            '서울 종로구 사직로 161',                     37.5759, 126.9768),
        ('익선동 한옥거리',          '서울 종로구 수표로28길 17',                  37.5741, 126.9897),
        ('망원한강공원',             '서울 마포구 마포나루길 467',                 37.5551, 126.8945),
        ('북촌한옥마을',             '서울 종로구 계동길 37',                      37.5826, 126.9850),
        ('해운대해수욕장',           '부산 해운대구 해운대해변로 264',             35.1587, 129.1604),
        ('광안리해수욕장',           '부산 수영구 광안해변로 219',                 35.1532, 129.1186),
        ('감천문화마을',             '부산 사하구 감내2로 203',                    35.0975, 129.0106),
        ('자갈치시장',               '부산 중구 자갈치해안로 52',                  35.0966, 129.0306),
        ('협재해수욕장',             '제주특별자치도 제주시 한림읍 협재리 2497-1', 33.3940, 126.2397),
        ('동문재래시장',             '제주특별자치도 제주시 관덕로14길 20',        33.5116, 126.5262),
        ('안목해변 커피거리',        '강원특별자치도 강릉시 창해로14번길 20-1',    37.7720, 128.9478),
        ('황리단길',                 '경상북도 경주시 포석로 1080',                35.8378, 129.2099),
        ('시부야 스크램블 교차로',   '일본 도쿄도 시부야구 도겐자카 2-2-1',         35.6595, 139.7005),
        ('도톤보리 글리코 사인',     '일본 오사카부 오사카시 주오구 도톤보리 1-10', 34.6687, 135.5013)
    returning id, place_name
),
-- 2. 모임 정보 (place_key 가 null 이면 장소 미정 모임 → place_name 만 저장)
--    day: 오늘부터 며칠 뒤 · start/end: 시각
info (title, content, purpose, area, max_member, day, start_at, end_at, status, place_key, place_name, host) as (
    values
        ('홍대 버스킹 구경하고 저녁 먹어요', '저녁에 홍대 거리 버스킹 보고 근처에서 가볍게 저녁 먹어요. 혼자 여행 중이신 분 환영해요!', 'meal', 'near', 4, 1, '18:30', '20:30', 'open', '홍대입구역 9번 출구', '홍대입구역 9번 출구', 'seoyeon.kim92@example.net'),
        ('성수 카페 투어 같이 해요', '성수동 카페 세 곳 정도 돌면서 디저트 나눠 먹어요. 사진 찍는 것 좋아하시는 분!', 'meal', 'near', 4, 2, '14:00', '17:00', 'open', '성수 연무장길', '성수 연무장길 입구', 'jimin0817@example.com'),
        ('경복궁 한복 입고 산책', '한복 대여해서 경복궁 한 바퀴 돌아요. 서로 사진 찍어 줄 분 구해요.', 'spot', 'near', 5, 2, '10:00', '12:30', 'open', '경복궁 광화문', '광화문 앞 매표소', 'sohee_han@example.org'),
        ('익선동 골목 맛집 탐방', '익선동 한옥 골목에서 점심 먹고 디저트까지! 줄 서는 곳은 같이 기다려요.', 'meal', 'near', 4, 3, '12:00', '14:00', 'open', '익선동 한옥거리', '익선동 한옥거리 입구', 'taeyang.cho@example.com'),
        ('망원 한강에서 노을 보기', '망원한강공원에서 돗자리 펴고 노을 봐요. 간식은 각자 조금씩 가져와요.', 'spot', 'near', 6, 1, '17:00', '19:00', 'open', '망원한강공원', '망원한강공원 망원나들목', 'yuna.heo@example.com'),
        ('북촌 아침 산책', '사람 붐비기 전에 북촌 골목을 천천히 걸어요. 조용히 걷는 거 좋아하시는 분.', 'spot', 'near', 3, 4, '08:00', '09:30', 'close', '북촌한옥마을', '북촌한옥마을 안내소 앞', 'jiho.seo@example.net'),
        ('해운대 아침 바다 산책', '해운대 해변 따라 걷고 근처에서 돼지국밥 먹어요.', 'spot', 'near', 4, 2, '07:30', '09:30', 'open', '해운대해수욕장', '해운대해수욕장 이벤트광장', 'hyunwoo.shin88@example.org'),
        ('광안대교 야경 보며 맥주 한잔', '광안리 해변에서 드론쇼 보고 가볍게 한잔해요. 성인만!', 'meal', 'near', 6, 3, '20:00', '22:00', 'open', '광안리해수욕장', '광안리해수욕장 중앙', 'jaehyun_song@example.org'),
        ('감천문화마을 사진 산책', '알록달록한 골목에서 사진 찍으며 천천히 둘러봐요.', 'spot', 'near', 4, 5, '13:00', '15:30', 'open', '감천문화마을', '감천문화마을 안내센터', 'dahyun.jeon@example.com'),
        ('자갈치시장 회 같이 먹어요', '혼자서는 양이 많은 회, 같이 나눠 먹어요. 비용은 n분의 1!', 'meal', 'near', 4, 4, '18:00', '20:00', 'open', '자갈치시장', '자갈치시장 신동아수산물시장 입구', 'hayoung.bae@example.net'),
        ('협재 바다 보며 피크닉', '협재 해변에서 피크닉해요. 날씨 좋으면 비양도까지 보여요.', 'spot', 'near', 5, 6, '11:00', '14:00', 'open', '협재해수욕장', '협재해수욕장 주차장 앞', 'yerin.ahn@example.net'),
        ('동문시장 야시장 먹방', '동문시장 야시장에서 이것저것 나눠 먹어요.', 'meal', 'near', 4, 6, '19:00', '21:00', 'close', '동문재래시장', '동문재래시장 8번 게이트', 'nayeon_moon@example.org'),
        ('안목해변 커피 한잔', '강릉 커피거리에서 바다 보며 커피 마셔요. 근처 여행 중이신 분 누구나.', 'meal', 'near', 3, 7, '15:00', '16:30', 'open', '안목해변 커피거리', '안목해변 커피거리 공영주차장', 'subin_oh@example.com'),
        ('황리단길 한옥 카페와 대릉원', '황리단길 구경하고 대릉원까지 걸어요.', 'spot', 'near', 4, 8, '13:30', '16:00', 'open', '황리단길', '황리단길 입구', 'seungwoo.baek@example.org'),
        ('시부야에서 라멘 먹어요', '시부야 근처 라멘집 같이 가요. 일본어 조금 할 줄 알아요!', 'meal', 'other', 4, 3, '19:00', '20:30', 'open', '시부야 스크램블 교차로', '시부야역 하치코 동상 앞', 'minjae.jung@example.org'),
        ('도톤보리 먹거리 투어', '타코야키, 쿠시카츠 나눠 먹으며 도톤보리 걸어요.', 'meal', 'other', 5, 5, '18:00', '20:30', 'open', '도톤보리 글리코 사인', '도톤보리 글리코 사인 앞', 'dohyun.yoon@example.net'),
        ('서울 근교 등산 같이 가실 분', '북한산 둘레길 가볍게 걸어요. 만날 곳은 참여하신 분들과 정할게요.', 'spot', 'other', 5, 9, '08:00', '13:00', 'open', null, '참여자와 의논해서 정해요', 'sungmin.ko@example.net'),
        ('부산 어디든 맛집 번개', '부산 여행 중이신 분, 그날 기분 따라 맛집 하나 정해서 가요.', 'meal', 'other', 4, 2, '12:00', '13:30', 'open', null, '부산 시내 (채팅으로 정해요)', 'kyungmin_nam@example.net'),
        ('제주 동쪽 드라이브 동행', '렌터카 있어요. 성산 쪽 같이 도실 분 구해요. 유류비만 나눠요.', 'spot', 'other', 4, 7, '09:00', '15:00', 'open', null, '제주 동쪽 (출발지는 채팅으로)', 'haeun.kang95@example.com'),
        ('기차 타고 당일치기 여행', '서울역에서 출발해서 가까운 소도시 하루 다녀와요. 어디 갈지 같이 정해요.', 'spot', 'other', 3, 5, '09:00', '19:00', 'open', null, '서울역 (자세한 곳은 채팅으로)', 'chaewon.kwon@example.org')
),
-- 3. 모임 (tbl_get_together)
together as (
    insert into tbl_get_together (place_id, place_name, together_title, together_content, together_purpose, together_area,
                                  together_max_member, together_start_date, together_end_date, together_status)
    select p.id, i.place_name, i.title, i.content, i.purpose::together_purpose, i.area::together_area,
           i.max_member,
           (current_date + i.day) + i.start_at::time,
           (current_date + i.day) + i.end_at::time,
           i.status::together_status
    from info i
    left join place p on p.place_name = i.place_key
    returning id, together_title
),
-- 4. 참여자 (모임장 + 함께하는 사람). 인원은 최대 인원보다 적게
joiner (title, email, role) as (
    select title, host, 'host' from info
    union all
    select * from (values
        ('홍대 버스킹 구경하고 저녁 먹어요', 'junho_lee@example.org', 'member'),
        ('홍대 버스킹 구경하고 저녁 먹어요', 'yujin.choi@example.net', 'member'),
        ('성수 카페 투어 같이 해요', 'eunji.lim@example.net', 'member'),
        ('경복궁 한복 입고 산책', 'minseok.hwang@example.com', 'member'),
        ('경복궁 한복 입고 산책', 'joonyoung.yang@example.com', 'member'),
        ('경복궁 한복 입고 산책', 'sieun.noh@example.org', 'member'),
        ('익선동 골목 맛집 탐방', 'jiwon.ha@example.com', 'member'),
        ('망원 한강에서 노을 보기', 'hyejin.yoo@example.net', 'member'),
        ('망원 한강에서 노을 보기', 'donghyun.ryu@example.org', 'member'),
        ('북촌 아침 산책', 'minji_jang@example.com', 'member'),
        ('북촌 아침 산책', 'woojin.cha@example.net', 'member'),
        ('해운대 아침 바다 산책', 'soyeon.ju@example.org', 'member'),
        ('광안대교 야경 보며 맥주 한잔', 'hojun.woo@example.com', 'member'),
        ('광안대교 야경 보며 맥주 한잔', 'arin.min@example.net', 'member'),
        ('광안대교 야경 보며 맥주 한잔', 'taehee.ji@example.org', 'member'),
        ('자갈치시장 회 같이 먹어요', 'jungwoo.kim@example.com', 'member'),
        ('협재 바다 보며 피크닉', 'seoah.lee@example.net', 'member'),
        ('협재 바다 보며 피크닉', 'gunwoo_park@example.org', 'member'),
        ('동문시장 야시장 먹방', 'yeji.choi93@example.com', 'member'),
        ('동문시장 야시장 먹방', 'hanbyul.jung@example.net', 'member'),
        ('동문시장 야시장 먹방', 'mingyu.kang@example.org', 'member'),
        ('황리단길 한옥 카페와 대릉원', 'dayoung.cho@example.com', 'member'),
        ('시부야에서 라멘 먹어요', 'sangwoo.yoon@example.net', 'member'),
        ('도톤보리 먹거리 투어', 'jiyoon.jang@example.org', 'member'),
        ('도톤보리 먹거리 투어', 'hyunjun.lim@example.com', 'member'),
        ('서울 근교 등산 같이 가실 분', 'suah.han@example.net', 'member'),
        ('제주 동쪽 드라이브 동행', 'yerin.ahn@example.net', 'member')
    ) as v(title, email, role)
)
insert into tbl_together_member (together_id, member_id, together_role)
select t.id, m.id, j.role::together_role
from joiner j
join together t on t.together_title = j.title
join tbl_member m on m.member_email = j.email and m.member_status = 'ACTIVE';

commit;

-- 확인용
-- select g.id, g.together_title, g.together_status, g.place_name, p.place_lat, p.place_lng,
--        (select count(*) from tbl_together_member tm where tm.together_id = g.id) as member_count
-- from tbl_get_together g left join tbl_place p on p.id = g.place_id order by g.id;
