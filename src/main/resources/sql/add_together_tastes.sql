-- //추가 이미 만들어 둔 DB 에 모임 취향 칸을 더하는 SQL (한 번만 실행)
--  create.sql 로 DB 를 새로 만들면 이미 들어 있어서 실행하지 않아도 돼요.
alter table tbl_get_together add column if not exists together_tastes varchar(255); -- 쉼표로 이음, 최대 5개 (예: '힐링,디저트')
