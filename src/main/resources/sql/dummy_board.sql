-- 자유게시판 더미 데이터 (export_board.sql 로 생성) · create.sql · dummy_member.sql 실행 뒤에 실행
-- 사진 파일은 dummy_uploads/ 폴더를 file.upload-dir 폴더에 복사해야 보인다
-- 다시 실행하면 같은 글이 하나 더 생긴다
begin;
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '청풍호반 오토캠핑장', '충북 제천시 청풍면 용곡길211번길 2', 36.9836736939361, 128.118605564709 where not exists (select 1 from tbl_place where place_name = '청풍호반 오토캠핑장');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '오키나와 추라우미 수족관', '424 Ishikawa, Motobu, Kunigami District, Okinawa 905-0206 일본', 26.694338, 127.8780131 where not exists (select 1 from tbl_place where place_name = '오키나와 추라우미 수족관');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '흰여울문화마을', '부산 영도구 영선동4가 605-3', 35.0794437460405, 129.043754090989 where not exists (select 1 from tbl_place where place_name = '흰여울문화마을');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '경암동철길마을', '전북특별자치도 군산시 경촌4길 14', 35.9813009300846, 126.736209102301 where not exists (select 1 from tbl_place where place_name = '경암동철길마을');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '투썸플레이스 역삼성홍타워점', '서울 강남구 테헤란로 138', 37.4996767757158, 127.03422416407 where not exists (select 1 from tbl_place where place_name = '투썸플레이스 역삼성홍타워점');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '나오시마 섬', '일본 〒761-3110 가가와현 Kagawa District, 나오시마조 나오시마 섬', 34.4574202, 133.9865766 where not exists (select 1 from tbl_place where place_name = '나오시마 섬');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '가배도 신논현점', '서울 강남구 강남대로110길 13', 37.5040145243332, 127.025944147951 where not exists (select 1 from tbl_place where place_name = '가배도 신논현점');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select 'My Khe Beach', 'My Khe Beach, Da Nang 550000 베트남', 16.0616944, 108.2469346 where not exists (select 1 from tbl_place where place_name = 'My Khe Beach');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '을밀대 강남점', '서울 강남구 테헤란로4길 46', 37.4956522326437, 127.029978320187 where not exists (select 1 from tbl_place where place_name = '을밀대 강남점');
insert into tbl_place (place_name, place_address, place_lat, place_lng) select '여수해상케이블카', '전남광주통합특별시 여수시 돌산읍 돌산로 3600-1', 34.7305914837711, 127.741531015302 where not exists (select 1 from tbl_place where place_name = '여수해상케이블카');
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'jungwoo.kim@example.com'), 'place', '제천 나즈막한 오토캠핑장', '텐트 안에서도 청풍호와 산 능선을 감상할 수 있습니다. 시간대에 따라 호수의 빛과 색감이 바뀌어서 경치 구경하는 거 좋아하는 캠퍼라면 강추드립니다.', (select id from tbl_place where place_name = '청풍호반 오토캠핑장' order by id limit 1), 'sight', '2026-12-20 10:32:16.956208', '2026-12-20 10:32:16.956208') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'gunwoo_park@example.org'), '사진만 봐도 공기가 맑은 게 느껴지네요! 제천은 아직 못 가 봤는데 다음 캠핑지로 찜해 두겠습니다👍', '2026-12-20 11:32:05.82479');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'haeun.kang95@example.com'), '저도 막 캠핑 다니기 시작했어요!! 제천은 아직 안 가 봤는데 추천 감사해요 😄', '2026-12-20 12:12:26.528924');
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', 'dff616fc-b648-4ebb-bc22-d78d1fe07726.jpg', '2026/12/20', 648295, '2026-12-20 10:32:16.982651') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'gunwoo_park@example.org'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'minjae.jung@example.org'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'haeun.kang95@example.com'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiho.seo@example.net'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'donghyun.ryu@example.org'), 'place', '12월에 혼자 가기 좋은 국내 여행지 있을까요?', '연말에 2박 3일 혼자 떠나려구요.
바다가 보였으면 좋겠고... 자전거 탈 수 있는 해안 도로도 있으면 좋겠어요!

추천 받습니다!!', null, NULL, '2026-12-20 11:09:50.229814', '2026-12-20 11:09:50.229814') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'dayoung.cho@example.com'), '혼자라면 강릉 괜찮아요. 경포호 주변에서 자전거 빌려서 호수 한 바퀴 돌고, 동해안 자전거길로 이어서 달릴 수 있슴당 🚲', '2026-12-20 11:37:39.196421');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'jimin0817@example.com'), '얼마 전에 할머니 모시고 속초 다녀왔는데 바다 바로 옆에 평지 구간도 많고, 중간에 카페와 해변도로가 이어져서 완전 힐링 코스였어요! 자전거 코스로도 딱일 듯용?!', '2026-12-20 11:47:50.266723');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'hyejin.yoo@example.net'), '제주도 해변가 유명한 거 같아요. 한림해수욕장 쪽에 전동자전거 빌려서 해안가 달릴 수 있던데요?', '2026-12-20 12:23:41.888252');
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'dayoung.cho@example.com'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jimin0817@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'suah.han@example.net'), 'talk', '여행 첫날 밤에 다들 머하시나요', '이번에 중국에서 열리는 팝업 보러가용
저는 숙소 도착하면 일단 근처 편의점부터 가는 편이걸랑요. 거기서만 파는 과자나 간식 구경하는 게 재밌더라구요.

다들 여행 첫날 밤 루틴 있으신가용?!', null, NULL, '2026-12-20 11:16:56.263193', '2026-12-20 11:16:56.263193') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'jimin0817@example.com'), '저두!! 그 지역의 편의점 가는 거 너무 좋아해용 특히 일본 자주 가는 편인데 첫날 밤은 반드시 컵라면..ㅎ', '2026-12-20 11:45:48.432601');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'minjae.jung@example.org'), '보통은 저도 편의점 가는데 요새는 숙소 근처 와인바 가는 거 같아요. 하루 일정 마무리하고 근처에서 한잔 하고 들어가기 딱 좋더라구요.', '2026-12-20 11:51:27.969737');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'jaehyun_song@example.org'), '저는 회고합니다 ㅋㅋㅋ 그날 여행 별점 매기는 편?', '2026-12-20 12:00:31.676775');
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', '9092d0e3-0eb2-4125-a92d-ac12f19dd7e0.jpg', '2026/12/20', 126246, '2026-12-20 11:16:56.284208') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jimin0817@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'gunwoo_park@example.org'), 'place', '첫 해외여행으로 겨울 오키나와 - 운전 없이 다녀온 추천 코스', '해외여행이 처음이라 가깝고 따뜻한 곳을 찾다가 12월 초에 오키나와로 떠났습니다. 패딩 없이 가벼운 겉옷만으로 다닐 수 있어서 좋았습니다. 운전이 자신 없어서 모노레일과 버스투어로만 다녔는데도 충분했어요!

겨울엔 바다 수영 대신 츄라우미 수족관 가보시는 걸 추천해요! 큰 수조 앞에 진짜 멍 때리고 한참 서 있게 됩니다...🥹

거리가 멀어서 버스로 이동하시는 걸 추천합니다.', (select id from tbl_place where place_name = '오키나와 추라우미 수족관' order by id limit 1), 'sight', '2026-12-20 11:26:57.50272', '2026-12-20 11:27:34.81343') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'minjae.jung@example.org'), '도쿄 사는데 오키나와는 한번밖에 못 가봤어요. 그것도 잠깐 출장으로 다녀온거라. 기회되면 꼭 가보겠습니다.', '2026-12-20 11:53:43.845726');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'yeji.choi93@example.com'), '일본 안 가봤는데 도시 말고 오키나와도 좋을 거 같네요 😊 혹시 실례가 아니라면 여행 경비 여쭤봐도 될까요??', '2026-12-20 11:56:53.094515');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'minji_jang@example.com'), '겨울에 따뜻한 오키나와!! 너무 좋겠어용~ 호캉스 하기에도 딱일 듯용ㅎㅎ', '2026-12-20 12:25:56.806183');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'yujin.choi@example.net'), '다음 가족 여행지는 오키나와로 계획해봐야겠어요 😀', '2026-12-20 12:45:16.709311');
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', 'c3d194bc-2490-4d4f-9b82-d6477465ffb3.jpg', '2026/12/20', 101878, '2026-12-20 11:26:57.529032') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jimin0817@example.com'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'minjae.jung@example.org'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yeji.choi93@example.com'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'minji_jang@example.com'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiho.seo@example.net'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yujin.choi@example.net'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'dayoung.cho@example.com'), 'talk', '흰여울마을 오션뷰 카페에서 떠드실 분 🗣️', '부산으로 이사왔는데 여기 카페들이 전부 절벽 위에 위치해 있어서 창밖이 전부 바다입니당

부산 오시면 여행 이야기 나누면서 편하게 한 잔 해용', (select id from tbl_place where place_name = '흰여울문화마을' order by id limit 1), 'cafe', '2026-12-20 11:42:25.660217', '2026-12-20 11:42:51.558594') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'jaehyun_song@example.org'), '오 저요 다음주 부산 가는데 연락 드릴게요', '2026-12-20 12:01:18.393434');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'hojun.woo@example.com'), '저 지금 부산입니닷!!! 내일 콘서트 있어서 내려왔어용 😆', '2026-12-20 12:03:40.168995');
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'minjae.jung@example.org'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jaehyun_song@example.org'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yerin.ahn@example.net'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'sungmin.ko@example.net'), 'place', '군산 시간여행 코스, 경암동 철길마을 들러 보세요!', '옛날 철길 따라 작은 가게들이 이어져 있어서 걷기만 해도 재밌습니다. 근대화 거리 쪽 건물들도 분위기가 독특하고요!

시간 여유 있으시면 새만금 방조제까지 드라이브나 자전거로 다녀오는 것도 추천해요.', (select id from tbl_place where place_name = '경암동철길마을' order by id limit 1), 'sight', '2026-12-20 12:08:42.092998', '2026-12-20 12:08:42.092998') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'yujin.choi@example.net'), '군산!! 맛집이 은근 많다던데 꼭 가볼게용', '2026-12-20 12:44:44.148583');
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', '8ab2f4c0-1d70-4760-883c-d67e52326f44.jpg', '2026/12/20', 139763, '2026-12-20 12:08:42.115731') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', 'bcabb341-0031-4d61-b379-c46b93e285bd.jpg', '2026/12/20', 270518, '2026-12-20 12:08:42.131945') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiho.seo@example.net'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yujin.choi@example.net'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'haeun.kang95@example.com'), 'talk', '퇴근 후 역삼에서 여행 수다 모임 하실 분 🙋🏻‍♀️', '퇴근하고 바로 집 가기 아쉬운 분들! 역삼역 근처 카페에서 여행, 캠핑 정보 나눠요!!

최근에 다녀온 곳, 가고 싶은 곳, 여행 꿀팁 뭐든 좋아요. 저녁 7시 쯤 한 시간 정도 가볍게 생각하고 있습니당 :)', (select id from tbl_place where place_name = '투썸플레이스 역삼성홍타워점' order by id limit 1), 'cafe', '2026-12-20 12:14:52.758681', '2026-12-20 12:14:52.758681') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'hyejin.yoo@example.net'), '안녕하세요. 혹시 주기적인 모임일까요?', '2026-12-20 12:24:40.129806');
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'minji_jang@example.com'), '왕 저요!! 해외 뷰 맛집 호텔 정보 같이 공유하면 너무 좋을 거 같아용 😆', '2026-12-20 12:28:15.117531');
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'hyejin.yoo@example.net'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yerin.ahn@example.net'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'hyejin.yoo@example.net'), 'place', '사람 적은 일본 소도시 찾는다면, 다카마쓰', '시코쿠에 있는 조용한 도시인데, 관광객이 적어서 여유롭게 다니기 좋아요. 리쓰린 공원은 연못과 소나무가 어우러진 정원이라 천천히 산책하기 딱입니다. 

이 지역이 사누키 우동의 본고장이라, 동네 우동집 몇 군데 돌아보는 재미도 있어요. 시간 되면 페리를 타고 예술 섬 나오시마에 다녀와보세요.

바닷가에 놓인 노란 호박 작품 앞에서 꼭 사진 남기시구요!', (select id from tbl_place where place_name = '나오시마 섬' order by id limit 1), 'sight', '2026-12-20 12:21:43.655167', '2026-12-20 12:21:43.655167') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'), '다카마쓰 가보고 싶어요... 옛날부터 가보고 싶었는데 내년 상반기에 꼭 가야겠어요', '2026-12-20 12:59:44.158965');
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', 'ce1558b5-e939-4450-b11d-93880a3ffa79.jpg', '2026/12/20', 121792, '2026-12-20 12:21:43.674998') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', '9c951ebf-2630-491d-98d3-06592b446dcc.jpg', '2026/12/20', 156652, '2026-12-20 12:21:43.695369') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiho.seo@example.net'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yujin.choi@example.net'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'jiho.seo@example.net'), 'talk', '신논현역 근처에서 여행 책 이야기 나눠요 📚', '신논현역 근처 서점 들렀다가 카페에서 여행 에세이나 가이드북 이야기 나눌 분 구합니다. 요즘 읽는 여행 책 하나씩 들고 와서 소개하면 재밌을 거 같아요. 

주말 오후에 편하게 만나요!', (select id from tbl_place where place_name = '가배도 신논현점' order by id limit 1), 'sight', '2026-12-20 12:36:53.214591', '2026-12-20 12:36:53.214591') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'jiwon.ha@example.com'), '여행 관련 책 소개라니 너무 좋은 시간 될 거 같아용~!', '2026-12-20 13:03:10.757247');
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yerin.ahn@example.net'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiwon.ha@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'yerin.ahn@example.net'), 'talk', '제주 애월에서 노을 같이 보실 분 !!', '혼자 제주 사는데 노을은 같이 보고 싶어서 올려요! 애월 해안도로 쪽에서 해 지는 시간에 맞춰 만나서 노을 보고, 근처에서 저녁도 같이 먹어요!

부담 없이 노을만 보고 헤어져도 좋아용', null, NULL, '2026-12-20 12:40:27.598719', '2026-12-20 12:40:57.757595') returning id into pid;
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', '711d74fe-71d4-4498-b846-5fb5b5370563.jpg', '2026/12/20', 73924, '2026-12-20 12:40:27.628047') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'yujin.choi@example.net'), 'talk', '해외여행 갈 때 꼭 챙기는 거!', '저는 멀티 어댑터랑 작은 접이식 장바구니 무조건 챙기는데 다들 머챙기세요??

현지 마트에서 장 볼 때 은근 유용하더라구요.
다들 필수템 먼지 공유해주세용
다음 여행 짐 살 때 참고하고 싶어용ㅎㅎ', null, NULL, '2026-12-20 12:44:04.205161', '2026-12-20 12:44:04.205161') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'), '음.. 저는 개인적으로 사진기요 ㅎㅎ 여행에서 남는 건 사진밖에 없더라구요..', '2026-12-20 13:00:49.486647');
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'junho_lee@example.org'), 'place', '다낭 3박 4일, 처음 가는 분들 위한 동선 정리 !!', '다낭은 공항에서 시내까지 차로 10~20분이라 도착하자마자 바로 여행을 시작할 수 있어요. 이동은 그랩(Grab) 앱으로 차를 부르면 편해요. 제가 다녀온 순서대로 정리해 볼게요!

📍 1일차 · 다낭 시내
미케비치 해변 산책으로 시작해요. 넓은 해변이라 맨발로 걷기 좋아요. 오후엔 한시장에서 기념품이랑 과일 구경하고, 밤엔 한강 위 용다리(드래곤 브리지) 야경을 보세요. 주말 밤에는 용 머리에서 불과 물을 뿜는 쇼도 해요.

📍 2일차 · 바나힐
케이블카를 타고 산 위로 올라가면 거대한 손이 받치고 있는 골든브릿지가 나와요. 산 위는 시내보다 꽤 쌀쌀하니 얇은 겉옷을 챙기세요. 사람이 많아서 아침 일찍 출발하는 걸 추천해요.

📍 3일차 · 오행산 + 호이안
오전엔 오행산(마블 마운틴)에 올라 동굴 사원과 바다 전망을 보고, 오후엔 호이안으로 이동해요. 가는 길에 코코넛 마을에서 동그란 바구니배 체험을 하면 재밌어요. 해 질 무렵 호이안 올드타운에 도착하면 골목마다 등불이 켜져요. 투본강에서 소원 등불 띄우는 것도 꼭 해 보세요 🏮

📍 4일차 · 손짜 반도
린응사에 가면 바다를 내려다보는 큰 해수관음상이 있어요. 전망이 정말 시원해요. 공항이 가까워서 마지막 날 일정으로 딱이에요.

🍜 꼭 먹어 볼 음식
미꽝(다낭식 비빔 쌀국수), 반쎄오(바삭한 베트남식 부침개), 반미, 그리고 코코넛 커피!

💡 팁
12월은 비가 자주 오는 편이라 우비나 작은 우산을 챙기세요. 사원에 갈 때는 어깨와 무릎을 가리는 옷을 입어야 해요.', (select id from tbl_place where place_name = 'My Khe Beach' order by id limit 1), 'sight', '2026-12-20 12:49:03.522467', '2026-12-20 12:49:03.522467') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'jiwon.ha@example.com'), '우와... 여행 정리 완전 잘하시네용 참고할게요 !!', '2026-12-20 13:02:18.408012');
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', '9b0c8e20-8244-4dd4-aa68-4c3f157e3928.jpg', '2026/12/20', 140433, '2026-12-20 12:49:03.541892') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_file (original_name, file_name, file_path, file_size, created_datetime) values ('post.jpg', 'f377b6ce-048d-4b90-8889-45e6c86f2b3e.jpg', '2026/12/20', 172912, '2026-12-20 12:49:03.556899') returning id into fid;
insert into tbl_file_post (id, post_id) values (fid, pid);
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiwon.ha@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'dohyun.yoon@example.net'), 'talk', '역삼역 근처에서 점심 같이 드실 분 🍚', '역삼역 근처에서 일하는 직장인이에요. 혼밥 말고 가끔은 여행 이야기, 사는 이야기하면서 점심 먹고 싶어서 올립니다.

다녀온 여행 이야기나 다음 여행 계획 나누면서 편하게 한 끼 합시다.

평일 12시 반 쯤 생각하고 있어요.', (select id from tbl_place where place_name = '을밀대 강남점' order by id limit 1), 'other', '2026-12-20 12:52:08.211406', '2026-12-20 12:52:24.752113') returning id into pid;
insert into tbl_post_comment (post_id, member_id, comment_content, created_datetime) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'), '을밀대에서 점심 먹나요? ㅎㅎ', '2026-12-20 13:01:11.600516');
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiwon.ha@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'seoyeon.kim92@example.net'), 'talk', '국내 기차 여행할 때 알아 두면 좋은 것들 🚆', '주말이나 연휴엔 KTX 표가 금방 나가서 미리 예매하는 게 좋아요. 

창가 자리 고를 때 바다 쪽 방향을 확인하면 풍경이 훨씬 좋아요. 역에 짐 보관함이 있는 곳도 많아서, 숙소 체크인 전에 짐 맡기고 가볍게 돌아다니면 편해요. 

기차 여행 좋아하시는 분들 꿀팁 더 알려 주세요!', null, NULL, '2026-12-20 12:54:59.66511', '2026-12-20 12:54:59.66511') returning id into pid;
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'yuna.heo@example.com'));
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiwon.ha@example.com'));
end $post$;
do $post$ declare pid bigint; fid bigint; begin
insert into tbl_post (member_id, post_category, post_title, post_content, place_id, place_kind, created_datetime, updated_datetime) values ((select id from tbl_member where member_email = 'yuna.heo@example.com'), 'place', '여수 밤바다는 진짜였어요.. 해상케이블카 강추', 'KTX를 타고 여수엑스포역에 내리면 바로 앞이 바다라서, 도착하자마자 여행이 시작되는 기분이 들어요. 첫날은 역에서 가까운 오동도부터 걸어 보세요. 바다 위로 길게 이어진 방파제 길을 따라 섬까지 들어가는데, 섬 안은 동백나무 숲길이라 천천히 산책하기 좋아요. 겨울 끝자락부터 봄까지는 빨간 동백꽃이 피어서 더 예쁘다고 해요.

점심은 여수에 왔으니 게장 정식을 꼭 드셔 보세요. 짭조름한 돌게장에 밥 한 그릇이 금방 사라져요. 반찬으로 나오는 갓김치도 여수 특산이라, 맛있으면 기념품으로 사 가도 좋아요.

오후에는 이순신광장 근처를 둘러보다가, 해가 질 무렵 해상케이블카를 타러 가세요. 바다 위를 가로질러 가는 케이블카라 창밖으로 돌산대교와 여수 앞바다가 한눈에 보여요. 낮보다는 해 질 무렵이나 밤에 타는 걸 추천해요. 바다 위로 다리 조명이 하나둘 켜지는 순간이 이번 여행에서 제일 기억에 남았어요.

케이블카에서 내려오면 바닷가를 따라 낭만포차 거리를 걸어 보세요. 노래로만 듣던 여수 밤바다를 실제로 보면서 해산물 한 접시 곁들이면 하루가 꽉 차요.

둘째 날 아침 일찍 일어날 수 있다면 돌산도 끝에 있는 향일암에 가 보세요. 바위 사이 좁은 길을 지나 올라가면 탁 트인 남해 바다가 펼쳐지는데, 일출 명소로도 유명해요. 시내에서 차로 한참 가야 해서, 일찍 출발하고 오후엔 여유 있게 기차 시간에 맞춰 돌아오면 1박 2일로도 충분해요.', (select id from tbl_place where place_name = '여수해상케이블카' order by id limit 1), 'sight', '2026-12-20 12:59:03.212107', '2026-12-20 12:59:03.212107') returning id into pid;
insert into tbl_post_like (post_id, member_id) values (pid, (select id from tbl_member where member_email = 'jiwon.ha@example.com'));
end $post$;
commit;
