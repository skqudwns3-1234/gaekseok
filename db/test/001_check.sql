-- =====================================================================
-- 001_check.sql — 001_init.sql 확인: 구조 + 예외를 일부러 일으켜 보기 (P042–P043)
-- 실행: mysql -u root -p --default-character-set=utf8mb4 --force --table -e "source db/test/001_check.sql"
--   --force : 일부러 낸 오류에서 멈추지 않고 끝까지 간다
--   오류는 "ERROR 번호 (상태) at line N: …"으로 나온다 → 바로 위 test 줄의 "기대"와 맞춰 본다
-- 안전: 넣고 지우고 바꾸는 것은 모두 START TRANSACTION … ROLLBACK 안이다.
--       끝에서 ROLLBACK 뒤 줄 수가 처음과 같은지 확인하고, 테스트가 쓴 AUTO_INCREMENT 번호만 되돌린다.
-- 테스트 값: 영화 코드 9999xxxx, 날짜 2099년, 아이디 zzcheck… — 실제 KOBIS 값과 겹치지 않게
-- 오류 번호: 1062 키 중복 · 1452 없는 부모 · 1451 자식이 있는 부모 · 3819 CHECK 위반
--            1406 너무 긴 값 · 1264 범위 밖 숫자 · 1292 잘못된 날짜 · 1048 NULL 불가
-- =====================================================================
USE boxoffice;
-- information_schema의 AUTO_INCREMENT·통계가 캐시 값이 아니라 지금 값으로 나오게
SET SESSION information_schema_stats_expiry = 0;

-- ---------------------------------------------------------------------
-- A. 환경
-- ---------------------------------------------------------------------
SELECT 'A01 버전·sql_mode — 기대: 8.0.46, STRICT_TRANS_TABLES·NO_ZERO_DATE 포함' AS test,
       VERSION() AS version, @@sql_mode AS sql_mode;
SELECT 'A02 시간대 — 기대: NOW와 UTC 차이 9시간' AS test,
       @@global.time_zone AS global_tz, @@session.time_zone AS session_tz,
       NOW() AS now_local, UTC_TIMESTAMP() AS now_utc,
       TIMESTAMPDIFF(HOUR, UTC_TIMESTAMP(), NOW()) AS diff_hours;
SELECT 'A03 DB 문자셋 — 기대: utf8mb4 / utf8mb4_0900_ai_ci' AS test,
       DEFAULT_CHARACTER_SET_NAME AS charset, DEFAULT_COLLATION_NAME AS collation_name
  FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = 'boxoffice';

-- ---------------------------------------------------------------------
-- B. 구조 — design.md 5절과 하나씩 대조
-- ---------------------------------------------------------------------
SELECT 'B01 표 9개 — 기대: 모두 InnoDB·utf8mb4_0900_ai_ci, 한글 COMMENT' AS test;
SELECT TABLE_NAME, ENGINE, TABLE_COLLATION, TABLE_COMMENT
  FROM information_schema.TABLES
 WHERE TABLE_SCHEMA = 'boxoffice'
 ORDER BY TABLE_NAME;

SELECT 'B02 칸 — 기대: design 5.1~5.9의 타입·NULL·기본값' AS test;
SELECT TABLE_NAME AS tbl, COLUMN_NAME AS col, COLUMN_TYPE AS type, IS_NULLABLE AS nullable,
       COLUMN_DEFAULT AS dflt, EXTRA AS extra
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = 'boxoffice'
 ORDER BY TABLE_NAME, ORDINAL_POSITION;

SELECT 'B03 FK 8개 — 기대: mg·mn·md·wr_member·wi_member CASCADE, dbo·wr_movie·wi_movie RESTRICT, UPDATE는 모두 RESTRICT' AS test;
SELECT CONSTRAINT_NAME, TABLE_NAME, REFERENCED_TABLE_NAME, DELETE_RULE, UPDATE_RULE
  FROM information_schema.REFERENTIAL_CONSTRAINTS
 WHERE CONSTRAINT_SCHEMA = 'boxoffice'
 ORDER BY TABLE_NAME, CONSTRAINT_NAME;

SELECT 'B04 CHECK 14개 (dbo 6·mem 1·wr 1·cl 6) — 기대: 모두 ENFORCED=YES' AS test;
SELECT tc.TABLE_NAME, cc.CONSTRAINT_NAME, tc.ENFORCED, cc.CHECK_CLAUSE
  FROM information_schema.CHECK_CONSTRAINTS cc
  JOIN information_schema.TABLE_CONSTRAINTS tc
    ON tc.CONSTRAINT_SCHEMA = cc.CONSTRAINT_SCHEMA AND tc.CONSTRAINT_NAME = cc.CONSTRAINT_NAME
 WHERE cc.CONSTRAINT_SCHEMA = 'boxoffice'
 ORDER BY tc.TABLE_NAME, cc.CONSTRAINT_NAME;

SELECT 'B05 키·인덱스 — 기대: dbo PRIMARY(target_dt,movie_cd)·uq(target_dt,rank_no)(002 뒤에는 ix)·ix(movie_cd,target_dt), wr ix(member_id,watched_on)' AS test;
SELECT TABLE_NAME, INDEX_NAME, NON_UNIQUE,
       GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS cols
  FROM information_schema.STATISTICS
 WHERE TABLE_SCHEMA = 'boxoffice'
 GROUP BY TABLE_NAME, INDEX_NAME, NON_UNIQUE
 ORDER BY TABLE_NAME, INDEX_NAME;

-- 처음 줄 수 (끝에서 ROLLBACK 뒤와 비교)
SELECT COUNT(*) INTO @b_mv  FROM movies;
SELECT COUNT(*) INTO @b_mg  FROM movie_genres;
SELECT COUNT(*) INTO @b_mn  FROM movie_nations;
SELECT COUNT(*) INTO @b_md  FROM movie_directors;
SELECT COUNT(*) INTO @b_dbo FROM daily_box_offices;
SELECT COUNT(*) INTO @b_mem FROM members;
SELECT COUNT(*) INTO @b_wr  FROM watch_records;
SELECT COUNT(*) INTO @b_wi  FROM wishes;
SELECT COUNT(*) INTO @b_cl  FROM collect_logs;
SELECT 'B06 처음 줄 수' AS test, @b_mv AS mv, @b_mg AS mg, @b_mn AS mn, @b_md AS md,
       @b_dbo AS dbo, @b_mem AS mem, @b_wr AS wr, @b_wi AS wi, @b_cl AS cl;

-- =====================================================================
START TRANSACTION;
-- =====================================================================

-- ---------------------------------------------------------------------
-- C. 정상 넣기
-- ---------------------------------------------------------------------
SELECT 'C01 영화 기본 줄 — 기대: 성공' AS test;
INSERT INTO movies (movie_cd, movie_nm, open_dt) VALUES ('99990001', '확인용 영화 Alpha', '2099-01-01');
INSERT INTO movies (movie_cd, movie_nm, open_dt) VALUES ('99990002', '확인용 영화 Beta', '2099-01-01');

SELECT 'C02 기본값 — 기대: detail_loaded=0, created_at=updated_at=지금(한국 시각)' AS test;
SELECT movie_cd, detail_loaded, created_at, updated_at, NOW() AS now_local FROM movies WHERE movie_cd = '99990001';

SELECT 'C03 장르 2·국가 1·감독 1 — 기대: 성공' AS test;
INSERT INTO movie_genres (movie_cd, genre_nm, seq) VALUES ('99990001', '드라마', 1), ('99990001', '스릴러', 2);
INSERT INTO movie_nations (movie_cd, nation_nm, seq) VALUES ('99990001', '한국', 1);
INSERT INTO movie_directors (movie_cd, director_nm, seq) VALUES ('99990001', '김확인', 1);

SELECT 'C04 박스오피스 1·2위 (매출 96.9억·누적 1,630억) — 기대: 성공, 값 그대로' AS test;
INSERT INTO daily_box_offices
  (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_inten, audi_change,
   audi_acc, scrn_cnt, show_cnt, sales_amt, sales_share, sales_acc)
VALUES
  ('2099-01-01', '99990001', 1, 0, 'NEW', 312502, 312502, 101420.7, 16890000, 1842, 9000, 9690000000, 45.3, 163000000000),
  ('2099-01-01', '99990002', 2, 54, 'OLD', 0, -6, NULL, 0, 0, 0, NULL, NULL, NULL);
SELECT target_dt, movie_cd, rank_no, audi_change, audi_acc, sales_amt, sales_share, sales_acc, collected_at
  FROM daily_box_offices WHERE target_dt = '2099-01-01' ORDER BY rank_no;

SELECT 'C05 회원 — 기대: 성공, role 기본값 USER' AS test;
INSERT INTO members (login_id, password_hash, nickname) VALUES ('zzcheck01', REPEAT('x', 60), '확인용');
SET @m1 = LAST_INSERT_ID();
SELECT member_id, login_id, role, CHAR_LENGTH(password_hash) AS hash_len, created_at FROM members WHERE member_id = @m1;

SELECT 'C06 관람 기록 (한글·이모지 한줄평) · 찜 · 수집 기록 — 기대: 성공, 이모지 그대로' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating, review)
VALUES (@m1, '99990001', '2099-01-02', 4.5, '좋았어요 🎬🍿');
SET @r1 = LAST_INSERT_ID();
INSERT INTO wishes (member_id, movie_cd) VALUES (@m1, '99990002');
INSERT INTO collect_logs (trigger_type, from_dt, to_dt, started_at, finished_at)
VALUES ('ADMIN', '2099-01-01', '2099-01-01', NOW(), NOW());
SELECT record_id, rating, review, CHAR_LENGTH(review) AS chars, LENGTH(review) AS bytes FROM watch_records WHERE record_id = @r1;
SELECT log_id, trigger_type, saved_days, skipped_days, failed_days, new_movies, message FROM collect_logs ORDER BY log_id DESC LIMIT 1;

-- ---------------------------------------------------------------------
-- D. 키 · 중복
-- ---------------------------------------------------------------------
SELECT 'D01 같은 날짜·같은 영화 두 번 — 기대: ERROR 1062 (PRIMARY)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-01', '99990001', 3, 0, 'OLD', 1, 1, 1, 1);

SELECT 'D02 같은 날짜·같은 순위 다른 영화 — 기대: 001만이면 ERROR 1062 (uq_dbo_date_rank), 002 뒤에는 성공 (공동 순위, E08)' AS test;
INSERT INTO movies (movie_cd, movie_nm) VALUES ('99990003', '100% 실화_특별판');
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-01', '99990003', 1, 0, 'OLD', 1, 1, 1, 1);

SELECT 'D03 다른 날짜의 같은 순위 — 기대: 성공' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-02', '99990001', 1, 0, 'OLD', 100, 16890100, 1500, 7000);

SELECT 'D04 한 영화에 같은 장르 두 번 — 기대: ERROR 1062' AS test;
INSERT INTO movie_genres (movie_cd, genre_nm, seq) VALUES ('99990001', '드라마', 3);

SELECT 'D05 같은 영화 두 번 찜 — 기대: ERROR 1062' AS test;
INSERT INTO wishes (member_id, movie_cd) VALUES (@m1, '99990002');

SELECT 'D06 대문자 아이디 ZZCHECK01 — 기대: ERROR 1062 (대소문자 무시)' AS test;
INSERT INTO members (login_id, password_hash, nickname) VALUES ('ZZCHECK01', REPEAT('x', 60), '대문자');

SELECT 'D07 끝 공백 아이디 "zzcheck01 " — 확인: 성공하면 서버가 앞뒤 공백을 꼭 잘라야 함' AS test;
INSERT INTO members (login_id, password_hash, nickname) VALUES ('zzcheck01 ', REPEAT('x', 60), '공백');
SELECT CONCAT('[', login_id, ']') AS login_id_bracketed, CHAR_LENGTH(login_id) AS len
  FROM members WHERE login_id LIKE 'zzcheck01%';

-- ---------------------------------------------------------------------
-- E. FK — 없는 부모를 가리키기
-- ---------------------------------------------------------------------
SELECT 'E01 없는 영화로 박스오피스 — 기대: ERROR 1452 (fk_dbo_movie)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-03', '99999999', 1, 0, 'NEW', 1, 1, 1, 1);

SELECT 'E02 없는 영화의 장르 — 기대: ERROR 1452 (fk_mg_movie)' AS test;
INSERT INTO movie_genres (movie_cd, genre_nm, seq) VALUES ('99999999', '드라마', 1);

SELECT 'E03 없는 회원의 관람 기록 — 기대: ERROR 1452 (fk_wr_member)' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (999999, '99990001', '2099-01-02', 3.0);

SELECT 'E04 없는 영화의 관람 기록 (RQ10 수집된 영화만) — 기대: ERROR 1452 (fk_wr_movie)' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99999999', '2099-01-02', 3.0);

SELECT 'E05 없는 영화 찜 — 기대: ERROR 1452 (fk_wi_movie)' AS test;
INSERT INTO wishes (member_id, movie_cd) VALUES (@m1, '99999999');

-- ---------------------------------------------------------------------
-- F. CHECK — 칸 값 조건
-- ---------------------------------------------------------------------
SELECT 'F01 순위 11 — 기대: ERROR 3819 (chk_dbo_rank_no)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-03', '99990001', 11, 0, 'OLD', 1, 1, 1, 1);

SELECT 'F02 순위 0 — 기대: ERROR 3819 (chk_dbo_rank_no)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-03', '99990001', 0, 0, 'OLD', 1, 1, 1, 1);

SELECT 'F03 신규 표시 ABC — 기대: ERROR 3819 (chk_dbo_old_new)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-03', '99990001', 1, 0, 'ABC', 1, 1, 1, 1);

SELECT 'F04 신규 표시 소문자 new — 확인: 정렬 규칙 때문에 통과하는지 (KOBIS는 대문자로 줌)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-03', '99990001', 1, 0, 'new', 1, 1, 1, 1);
SELECT target_dt, rank_old_and_new FROM daily_box_offices WHERE target_dt = '2099-01-03';

SELECT 'F05 그날 관객 -1 — 기대: ERROR 3819 (chk_dbo_audi_cnt)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-04', '99990001', 1, 0, 'OLD', -1, 1, 1, 1);

SELECT 'F06 누적 관객 -1 — 기대: ERROR 3819 (chk_dbo_audi_acc)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-04', '99990001', 1, 0, 'OLD', 1, -1, 1, 1);

SELECT 'F07 스크린 -1 — 기대: ERROR 3819 (chk_dbo_scrn_cnt)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-04', '99990001', 1, 0, 'OLD', 1, 1, -1, 1);

SELECT 'F08 상영 횟수 -1 — 기대: ERROR 3819 (chk_dbo_show_cnt)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-04', '99990001', 1, 0, 'OLD', 1, 1, 1, -1);

SELECT 'F09 평점 6.0 — 기대: ERROR 3819 (chk_wr_rating)' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99990001', '2099-01-02', 6.0);

SELECT 'F10 평점 0.9 — 기대: ERROR 3819 (chk_wr_rating)' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99990001', '2099-01-02', 0.9);

SELECT 'F11 평점 경계 1.0 · 5.0 — 기대: 성공' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99990001', '2099-01-02', 1.0), (@m1, '99990001', '2099-01-02', 5.0);

SELECT 'F12 평점 3.25 — 기대: 오류 없이 3.3으로 저장 (EX-18: DB로는 못 막음)' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99990001', '2099-01-02', 3.25);
SHOW WARNINGS;
SELECT record_id, rating AS stored_rating FROM watch_records WHERE record_id = LAST_INSERT_ID();

SELECT 'F13 평점 5.04 — 기대: 5.0으로 반올림돼 통과' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99990001', '2099-01-02', 5.04);
SELECT record_id, rating AS stored_rating FROM watch_records WHERE record_id = LAST_INSERT_ID();

SELECT 'F14 평점 5.05 — 기대: 5.1로 반올림된 뒤 ERROR 3819' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99990001', '2099-01-02', 5.05);

SELECT 'F15 권한 BOSS — 기대: ERROR 3819 (chk_mem_role)' AS test;
INSERT INTO members (login_id, password_hash, nickname, role) VALUES ('zzcheck02', REPEAT('x', 60), '권한', 'BOSS');

SELECT 'F16 권한 소문자 admin — 확인: 정렬 규칙 때문에 통과하는지 (서버는 늘 대문자로 씀)' AS test;
INSERT INTO members (login_id, password_hash, nickname, role) VALUES ('zzcheck03', REPEAT('x', 60), '소문자', 'admin');
SELECT login_id, role FROM members WHERE login_id = 'zzcheck03';

SELECT 'F17 수집 방식 X — 기대: ERROR 3819 (chk_cl_trigger_type)' AS test;
INSERT INTO collect_logs (trigger_type, from_dt, to_dt, started_at, finished_at) VALUES ('X', '2099-01-01', '2099-01-01', NOW(), NOW());

SELECT 'F18 기간 거꾸로 (시작 > 끝) — 기대: ERROR 3819 (chk_cl_period)' AS test;
INSERT INTO collect_logs (trigger_type, from_dt, to_dt, started_at, finished_at) VALUES ('ADMIN', '2099-01-05', '2099-01-01', NOW(), NOW());

SELECT 'F19 같은 날 하루 기간 (시작 = 끝) — 기대: 성공' AS test;
INSERT INTO collect_logs (trigger_type, from_dt, to_dt, started_at, finished_at) VALUES ('AUTO', '2099-01-05', '2099-01-05', NOW(), NOW());

SELECT 'F20 저장한 날 -1 — 기대: ERROR 3819 (chk_cl_saved_days)' AS test;
INSERT INTO collect_logs (trigger_type, from_dt, to_dt, started_at, finished_at, saved_days) VALUES ('ADMIN', '2099-01-01', '2099-01-01', NOW(), NOW(), -1);

-- ---------------------------------------------------------------------
-- G. 타입 · 길이 · 형식 (엄격 모드)
-- ---------------------------------------------------------------------
SELECT 'G01 영화 코드 9자리 — 기대: ERROR 1406' AS test;
INSERT INTO movies (movie_cd, movie_nm) VALUES ('999900011', '9자리');

SELECT 'G02 영화 코드 7자리 — 확인: 성공하면 8자리 검사는 서버(파싱)가 해야 함' AS test;
INSERT INTO movies (movie_cd, movie_nm) VALUES ('9999001', '7자리');
SELECT CONCAT('[', movie_cd, ']') AS code_bracketed, CHAR_LENGTH(movie_cd) AS len FROM movies WHERE movie_nm = '7자리';

SELECT 'G03 제목 300자 — 기대: 성공 / 301자 — 기대: ERROR 1406' AS test;
INSERT INTO movies (movie_cd, movie_nm) VALUES ('99990004', REPEAT('가', 300));
INSERT INTO movies (movie_cd, movie_nm) VALUES ('99990005', REPEAT('가', 301));

SELECT 'G04 제목 NULL — 기대: ERROR 1048' AS test;
INSERT INTO movies (movie_cd, movie_nm) VALUES ('99990006', NULL);

SELECT 'G05 닉네임 10자 — 기대: 성공 / 11자 — 기대: ERROR 1406' AS test;
INSERT INTO members (login_id, password_hash, nickname) VALUES ('zzcheck04', REPEAT('x', 60), '가나다라마바사아자차');
INSERT INTO members (login_id, password_hash, nickname) VALUES ('zzcheck05', REPEAT('x', 60), '가나다라마바사아자차카');

SELECT 'G06 비밀번호 해시 61자 — 기대: ERROR 1406' AS test;
INSERT INTO members (login_id, password_hash, nickname) VALUES ('zzcheck06', REPEAT('x', 61), '해시');

SELECT 'G07 한줄평 100자(한글) · 100자(이모지) — 기대: 성공 / 101자 — 기대: ERROR 1406' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating, review) VALUES (@m1, '99990001', '2099-01-02', 4.0, REPEAT('가', 100));
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating, review) VALUES (@m1, '99990001', '2099-01-02', 4.0, REPEAT('🎬', 100));
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating, review) VALUES (@m1, '99990001', '2099-01-02', 4.0, REPEAT('가', 101));

SELECT 'G08 감독 이름 51자 — 기대: ERROR 1406' AS test;
INSERT INTO movie_directors (movie_cd, director_nm, seq) VALUES ('99990001', REPEAT('김', 51), 2);

SELECT 'G09 없는 날짜 2099-02-30 — 기대: ERROR 1292' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99990001', '2099-02-30', 3.0);

SELECT 'G10 0000-00-00 날짜 — 기대: ERROR 1292' AS test;
INSERT INTO watch_records (member_id, movie_cd, watched_on, rating) VALUES (@m1, '99990001', '0000-00-00', 3.0);

SELECT 'G11 관객 증감률 1억 % — 기대: ERROR 1264 (DECIMAL(9,1) 범위 밖)' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_change, audi_acc, scrn_cnt, show_cnt)
VALUES ('2099-01-05', '99990001', 1, 0, 'OLD', 1, 100000000.0, 1, 1, 1);

SELECT 'G12 매출 점유율 100.0 — 기대: 성공' AS test;
INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, audi_cnt, audi_acc, scrn_cnt, show_cnt, sales_share)
VALUES ('2099-01-06', '99990001', 1, 0, 'OLD', 1, 1, 1, 1, 100.0);

SELECT 'G13 상세 여부에 2 — 확인: BOOLEAN은 TINYINT라 통과하는지 (서버는 TRUE/FALSE만 씀)' AS test;
UPDATE movies SET detail_loaded = 2 WHERE movie_cd = '99990002';
SELECT movie_cd, detail_loaded FROM movies WHERE movie_cd = '99990002';

-- ---------------------------------------------------------------------
-- H. 바뀔 때 갱신되는 시각
-- ---------------------------------------------------------------------
SELECT 'H01 영화 줄 수정 1초 뒤 — 기대: updated_at > created_at (ON UPDATE)' AS test;
DO SLEEP(1);
UPDATE movies SET movie_nm_en = 'Alpha', detail_loaded = TRUE WHERE movie_cd = '99990001';
SELECT movie_cd, created_at, updated_at, updated_at > created_at AS updated_later FROM movies WHERE movie_cd = '99990001';

SELECT 'H02 관람 기록 수정 — 기대: updated_at > created_at' AS test;
UPDATE watch_records SET rating = 4.0 WHERE record_id = @r1;
SELECT record_id, created_at, updated_at, updated_at > created_at AS updated_later FROM watch_records WHERE record_id = @r1;

-- ---------------------------------------------------------------------
-- I. 정렬 규칙 · 검색 (BR-16, EX-27)
-- ---------------------------------------------------------------------
SELECT 'I01 소문자 alpha로 검색 — 기대: "확인용 영화 Alpha"를 찾음 (대소문자 무시)' AS test;
SELECT movie_cd, movie_nm FROM movies WHERE movie_nm LIKE '%alpha%';

SELECT 'I02 "%" 그대로 검색 — 기대: 이스케이프 없으면 확인용 영화가 모두 걸림 / \\% 로 쓰면 "100% 실화_특별판"만' AS test;
SELECT COUNT(*) AS no_escape_hits FROM movies WHERE movie_cd LIKE '9999%' AND movie_nm LIKE '%%%';
SELECT movie_cd, movie_nm AS escaped_hit FROM movies WHERE movie_cd LIKE '9999%' AND movie_nm LIKE '%\%%';

SELECT 'I03 "_" 그대로 검색 — 기대: \\_ 로 쓰면 "100% 실화_특별판"만' AS test;
SELECT COUNT(*) AS no_escape_hits FROM movies WHERE movie_cd LIKE '9999%' AND movie_nm LIKE '%_%';
SELECT movie_cd, movie_nm AS escaped_hit FROM movies WHERE movie_cd LIKE '9999%' AND movie_nm LIKE '%\_%';

-- ---------------------------------------------------------------------
-- J. 지우기 · 바꾸기 (D5)
-- ---------------------------------------------------------------------
SELECT 'J01 박스오피스·기록이 있는 영화 지우기 — 기대: ERROR 1451 (RESTRICT)' AS test;
DELETE FROM movies WHERE movie_cd = '99990001';

SELECT 'J02 찜·박스오피스가 있는 영화 지우기 — 기대: ERROR 1451' AS test;
DELETE FROM movies WHERE movie_cd = '99990002';

SELECT 'J03 기록이 있는 영화의 코드 바꾸기 — 기대: ERROR 1451 (ON UPDATE도 RESTRICT)' AS test;
UPDATE movies SET movie_cd = '99990009' WHERE movie_cd = '99990001';

SELECT 'J04 장르·국가·감독만 있는 영화 지우기 — 기대: 성공, 자식 줄 0 (CASCADE)' AS test;
INSERT INTO movies (movie_cd, movie_nm) VALUES ('99990007', '자식만 있는 영화');
INSERT INTO movie_genres (movie_cd, genre_nm, seq) VALUES ('99990007', '코미디', 1);
INSERT INTO movie_nations (movie_cd, nation_nm, seq) VALUES ('99990007', '미국', 1);
INSERT INTO movie_directors (movie_cd, director_nm, seq) VALUES ('99990007', '박확인', 1);
DELETE FROM movies WHERE movie_cd = '99990007';
SELECT (SELECT COUNT(*) FROM movies WHERE movie_cd = '99990007') AS mv,
       (SELECT COUNT(*) FROM movie_genres WHERE movie_cd = '99990007') AS mg,
       (SELECT COUNT(*) FROM movie_nations WHERE movie_cd = '99990007') AS mn,
       (SELECT COUNT(*) FROM movie_directors WHERE movie_cd = '99990007') AS md;

SELECT 'J05 회원 지우기 — 기대: 성공, 그 회원의 관람 기록·찜 0 (CASCADE)' AS test;
SELECT (SELECT COUNT(*) FROM watch_records WHERE member_id = @m1) AS wr_before,
       (SELECT COUNT(*) FROM wishes WHERE member_id = @m1) AS wi_before;
DELETE FROM members WHERE member_id = @m1;
SELECT (SELECT COUNT(*) FROM watch_records WHERE member_id = @m1) AS wr_after,
       (SELECT COUNT(*) FROM wishes WHERE member_id = @m1) AS wi_after;

SELECT 'J06 회원이 지워진 뒤 그 영화 지우기 — 기대: 여전히 ERROR 1451 (박스오피스가 남아 있음)' AS test;
DELETE FROM movies WHERE movie_cd = '99990001';

-- =====================================================================
ROLLBACK;
-- =====================================================================

-- ---------------------------------------------------------------------
-- K. 정리 확인
-- ---------------------------------------------------------------------
SELECT 'K01 ROLLBACK 뒤 줄 수 — 기대: 모두 same=1 (처음과 같음)' AS test;
SELECT (SELECT COUNT(*) FROM movies)            = @b_mv  AS mv_same,
       (SELECT COUNT(*) FROM movie_genres)      = @b_mg  AS mg_same,
       (SELECT COUNT(*) FROM movie_nations)     = @b_mn  AS mn_same,
       (SELECT COUNT(*) FROM movie_directors)   = @b_md  AS md_same,
       (SELECT COUNT(*) FROM daily_box_offices) = @b_dbo AS dbo_same,
       (SELECT COUNT(*) FROM members)           = @b_mem AS mem_same,
       (SELECT COUNT(*) FROM watch_records)     = @b_wr  AS wr_same,
       (SELECT COUNT(*) FROM wishes)            = @b_wi  AS wi_same,
       (SELECT COUNT(*) FROM collect_logs)      = @b_cl  AS cl_same;

-- ROLLBACK해도 AUTO_INCREMENT 번호는 돌아오지 않는다 → 되돌림.
-- 줄이 있는 표는 "가장 큰 번호 + 1"로 맞춰질 뿐이라 실제 데이터에는 영향 없음
ALTER TABLE members       AUTO_INCREMENT = 1;
ALTER TABLE watch_records AUTO_INCREMENT = 1;
ALTER TABLE collect_logs  AUTO_INCREMENT = 1;

SELECT 'K02 다음 번호 — 기대: 빈 표면 1 (또는 NULL)' AS test;
SELECT TABLE_NAME, AUTO_INCREMENT
  FROM information_schema.TABLES
 WHERE TABLE_SCHEMA = 'boxoffice' AND TABLE_NAME IN ('members', 'watch_records', 'collect_logs')
 ORDER BY TABLE_NAME;

SELECT 'END 확인 끝' AS test;
