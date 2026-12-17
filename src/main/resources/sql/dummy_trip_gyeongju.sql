-- =============================================================
-- 수첩 확인용 임시 여행: 경주 2박 3일 (회원 id 51)
--  · 2026-12-13 ~ 2026-12-15, 상태 save → 끝난 여행이라 수첩 저장 대상
--    (자동 저장이 켜져 있으면 수첩 목록을 열 때 바로 수첩으로 바뀐다)
--  · 장소는 이름이 같은 장소가 없을 때만 새로 넣는다
--  · 다시 실행하면 같은 여행이 하나 더 생긴다
-- =============================================================

begin;

insert into tbl_place (place_name, place_address, place_lat, place_lng)
select v.name, v.addr, v.lat, v.lng
from (values
    ('대릉원',             '경상북도 경주시 황남동 31-1',          35.8381, 129.2114),
    ('황리단길',           '경상북도 경주시 포석로 1080',          35.8378, 129.2099),
    ('첨성대',             '경상북도 경주시 인왕동 839-1',         35.8347, 129.2190),
    ('동궁과 월지',        '경상북도 경주시 원화로 102',           35.8347, 129.2266),
    ('불국사',             '경상북도 경주시 불국로 385',           35.7901, 129.3320),
    ('석굴암',             '경상북도 경주시 불국로 873-243',       35.7950, 129.3497),
    ('보문호수',           '경상북도 경주시 신평동 보문로',        35.8432, 129.2860),
    ('경주 교촌마을',      '경상북도 경주시 교촌길 39-2',          35.8296, 129.2152),
    ('국립경주박물관',     '경상북도 경주시 일정로 186',           35.8293, 129.2280),
    ('문무대왕릉',         '경상북도 경주시 문무대왕면 봉길리',    35.7389, 129.4878),
    ('주상절리 파도소리길', '경상북도 경주시 양남면 읍천리',       35.6966, 129.4757)
) as v(name, addr, lat, lng)
where not exists (select 1 from tbl_place p where p.place_name = v.name);

with trip as (
    insert into tbl_trip (member_id, destination_id, departure_id, trip_category, trip_title,
                          trip_start_date, trip_end_date, trip_status)
    values (51,
            (select id from tbl_destination where destination_name = '경주' and destination_type = 'city'),
            (select id from tbl_destination where destination_name = '대한민국' and destination_type = 'country'),
            'domestic', '천년 고도 경주 2박 3일', '2026-12-13', '2026-12-15', 'save')
    returning id
), days as (
    insert into tbl_trip_day (trip_id, trip_day, trip_day_title)
    select trip.id, d.day, d.title
    from trip, (values
        (timestamp '2026-12-13', '신라의 중심을 걷다'),
        (timestamp '2026-12-14', '불국사와 석굴암'),
        (timestamp '2026-12-15', '동해 바다로 마무리')
    ) as d(day, title)
    returning id, trip_day
)
insert into tbl_schedule (trip_day_id, member_id, place_id, schedule_title, schedule_start_time, schedule_memo)
select days.id, 51,
       (select p.id from tbl_place p where p.place_name = s.place order by p.id limit 1),
       s.place, days.trip_day + s.at, s.memo
from days
join (values
    (date '2026-12-13', interval '10 hours 30 minutes', '대릉원',             '천마총 내부도 꼭 보기'),
    (date '2026-12-13', interval '12 hours 30 minutes', '황리단길',           '점심 · 한옥 카페'),
    (date '2026-12-13', interval '15 hours',            '첨성대',             null),
    (date '2026-12-13', interval '18 hours 30 minutes', '동궁과 월지',        '야경 명소'),
    (date '2026-12-14', interval '9 hours 30 minutes',  '불국사',             '아침 일찍 가면 한적함'),
    (date '2026-12-14', interval '12 hours',            '석굴암',             null),
    (date '2026-12-14', interval '15 hours',            '보문호수',           '호숫가 산책'),
    (date '2026-12-14', interval '19 hours',            '경주 교촌마을',      '저녁 · 교동법주'),
    (date '2026-12-15', interval '10 hours',            '국립경주박물관',     '성덕대왕신종'),
    (date '2026-12-15', interval '13 hours',            '문무대왕릉',         null),
    (date '2026-12-15', interval '15 hours',            '주상절리 파도소리길', '돌아가기 전 바다 산책')
) as s(day, at, place, memo) on s.day = days.trip_day::date;

commit;

-- 확인: 방금 만든 여행
select t.id, t.trip_title, t.trip_status, count(distinct d.id) as days, count(s.id) as schedules
from tbl_trip t
join tbl_trip_day d on d.trip_id = t.id
left join tbl_schedule s on s.trip_day_id = d.id
where t.member_id = 51 and t.trip_title = '천년 고도 경주 2박 3일'
group by t.id order by t.id desc limit 1;
