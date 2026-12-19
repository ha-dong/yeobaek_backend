select * from tbl_member;
select * from tbl_trip;
select * from tbl_trip_day;
select * from tbl_schedule;
select * from tbl_auth;
select * from tbl_member_setting;
select * from tbl_oauth;
select * from tbl_preference;

delete from tbl_trip where id = 4;
delete from tbl_trip_day where trip_id = 4;
delete from tbl_schedule where trip_day_id <= 14;
