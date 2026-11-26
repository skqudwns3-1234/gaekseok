-- =====================================================================
-- 001_init.sql — DB와 표 9개 만들기 (P042–P043)
-- 근거: docs/design.md 5~6절 (A. 데이터베이스, 0.3 확정 P035), docs/db-design-review.md
-- 실행: mysql -u root -p --default-character-set=utf8mb4 -e "source db/001_init.sql"
--       (오류가 나면 그 자리에서 멈춘다. --force를 붙이지 않는다)
-- 규칙:
--   - DROP · IF NOT EXISTS를 쓰지 않는다. 이미 있으면 오류로 멈춰 알려 준다 (6절)
--   - 이미 실행한 이 파일은 고치지 않고, 바꿀 일이 생기면 002_….sql을 더한다
--   - 표를 만드는 문장(DDL)은 트랜잭션으로 묶이지 않는다 → 중간에 멈추면 앞의 표는 남는다
--   - 비밀번호·인증키를 적지 않는다
-- 제약 이름: fk_<자식>_<부모>, uq_<표>_<칸>, ix_<표>_<칸>, chk_<표>_<칸>
--   표 줄임: mv movies · mg movie_genres · mn movie_nations · md movie_directors
--           dbo daily_box_offices · mem members · wr watch_records · wi wishes · cl collect_logs
-- =====================================================================

-- 5.0 공통: utf8mb4(이모지까지), utf8mb4_0900_ai_ci(대소문자 무시 비교 → 제목 검색 BR-16)
CREATE DATABASE boxoffice
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE boxoffice;

-- ---------------------------------------------------------------------
-- 5.1 movies — 영화 (KOBIS)
--   박스오피스에 처음 나오면 기본 줄(코드·제목·개봉일)을 먼저 넣고,
--   상세를 받으면 나머지를 채운다 (D1·D11·D13·D14, BR-04)
-- ---------------------------------------------------------------------
CREATE TABLE movies (
  -- KOBIS movieCd, 실측 830줄 모두 숫자 8자리. 다른 표의 movie_cd도 모두 CHAR(8) (FK는 타입이 같아야 함)
  movie_cd        CHAR(8)       NOT NULL,
  -- 제목, 앞뒤 공백 제거(EX-28). 상세를 받으면 상세 제목으로 (D13). 실측 최대 106자 → 2배 이상 (D16)
  movie_nm        VARCHAR(300)  NOT NULL,
  movie_nm_en     VARCHAR(300)  NULL DEFAULT NULL,
  -- 개봉일: 박스오피스 값, 비었을 때만 상세 값 (D11). " "는 NULL로 (EX-28)
  open_dt         DATE          NULL DEFAULT NULL,
  prdt_year       SMALLINT      NULL DEFAULT NULL,
  show_tm         SMALLINT      NULL DEFAULT NULL,
  type_nm         VARCHAR(20)   NULL DEFAULT NULL,
  prdt_stat_nm    VARCHAR(20)   NULL DEFAULT NULL,
  -- 관람 등급: 심의 목록(audits)의 마지막 것 (D14)
  watch_grade_nm  VARCHAR(50)   NULL DEFAULT NULL,
  -- 상세를 받았나. FALSE면 다음 수집 때 다시 시도 (BR-04). 새 영화 수도 이 값으로 셈 (⑤ ON DUPLICATE KEY)
  detail_loaded   BOOLEAN       NOT NULL DEFAULT FALSE,
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (movie_cd)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '영화 — KOBIS 박스오피스·영화 상세 (design 5.1)';

-- ---------------------------------------------------------------------
-- 5.2~5.4 영화의 장르·국가·감독 (D1) — 세 표 모양이 같다
--   영화를 지우면 같이 지워짐 (CASCADE, D5). 상세 저장은 한 트랜잭션: 지우고 다시 넣기
--   seq = KOBIS가 준 순서(1부터). 첫 장르는 아이콘·색, 첫 국가는 한국/외국 구분
-- ---------------------------------------------------------------------
CREATE TABLE movie_genres (
  movie_cd   CHAR(8)      NOT NULL,
  genre_nm   VARCHAR(20)  NOT NULL,   -- 실측 18종, 최대 길이의 2배 이상 (D16)
  seq        TINYINT      NOT NULL,
  PRIMARY KEY (movie_cd, genre_nm),   -- 한 영화에 같은 장르 한 번 (복합 PK)
  CONSTRAINT fk_mg_movie FOREIGN KEY (movie_cd) REFERENCES movies (movie_cd)
    ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '영화의 장르 — 1~5개 (design 5.2, D1)';

CREATE TABLE movie_nations (
  movie_cd   CHAR(8)      NOT NULL,
  nation_nm  VARCHAR(30)  NOT NULL,
  seq        TINYINT      NOT NULL,
  PRIMARY KEY (movie_cd, nation_nm),
  CONSTRAINT fk_mn_movie FOREIGN KEY (movie_cd) REFERENCES movies (movie_cd)
    ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '영화의 제작 국가 (design 5.3, D1)';

CREATE TABLE movie_directors (
  movie_cd     CHAR(8)      NOT NULL,
  -- KOBIS가 사람 코드를 주지 않아 이름으로만 구분 (동명이인 구분 불가 — 보고서 한계). 감독 0명이면 줄 없음
  director_nm  VARCHAR(50)  NOT NULL,
  seq          TINYINT      NOT NULL,
  PRIMARY KEY (movie_cd, director_nm),
  CONSTRAINT fk_md_movie FOREIGN KEY (movie_cd) REFERENCES movies (movie_cd)
    ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '영화의 감독 — 0~3명, 이름만 (design 5.4, D1)';

-- ---------------------------------------------------------------------
-- 5.5 daily_box_offices — 일별 박스오피스 (D2·D3·D7)
--   한 날짜의 10줄은 한 트랜잭션 (BR-05). 수집 원본이라 지우지 않음
--   안 두는 칸: 제목(movies와 JOIN), rnum, salesInten·salesChange
-- ---------------------------------------------------------------------
CREATE TABLE daily_box_offices (
  target_dt         DATE          NOT NULL,
  movie_cd          CHAR(8)       NOT NULL,
  rank_no           TINYINT       NOT NULL,   -- rank는 MySQL 8 예약어 → rank_no
  rank_inten        SMALLINT      NOT NULL,   -- 실측 -6 ~ +54
  rank_old_and_new  CHAR(3)       NOT NULL,   -- NEW / OLD
  audi_cnt          INT           NOT NULL,
  audi_inten        INT           NULL DEFAULT NULL,
  audi_change       DECIMAL(9,1)  NULL DEFAULT NULL,   -- 실측 최대 101,420.7 %
  audi_acc          INT           NOT NULL,   -- 재개봉작은 첫 개봉 포함 (실측 최대 1,689만)
  scrn_cnt          INT           NOT NULL,   -- 종료 임박(BR-08) 재료
  show_cnt          INT           NOT NULL,
  sales_amt         BIGINT        NULL DEFAULT NULL,   -- 실측 최대 96.9억 → INT(약 21억) 초과 (D7)
  sales_share       DECIMAL(4,1)  NULL DEFAULT NULL,
  sales_acc         BIGINT        NULL DEFAULT NULL,   -- 실측 최대 1,630억
  collected_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  -- 같은 날 같은 영화는 한 줄 (D2). 날짜별 화면(FR-04)은 이 키로 찾음
  PRIMARY KEY (target_dt, movie_cd),
  -- 같은 날 같은 순위는 한 줄 (실측 동순위 0건)
  CONSTRAINT uq_dbo_date_rank UNIQUE (target_dt, rank_no),
  -- 영화 기준으로 날짜순 조회(FR-07~09: 추이·N일차·돌파일). FK용 인덱스도 겸함
  INDEX ix_dbo_movie_date (movie_cd, target_dt),
  -- 기록이 있는 영화는 못 지움 (D5)
  CONSTRAINT fk_dbo_movie FOREIGN KEY (movie_cd) REFERENCES movies (movie_cd)
    ON DELETE RESTRICT,
  CONSTRAINT chk_dbo_rank_no    CHECK (rank_no BETWEEN 1 AND 10),
  CONSTRAINT chk_dbo_old_new    CHECK (rank_old_and_new IN ('NEW', 'OLD')),
  CONSTRAINT chk_dbo_audi_cnt   CHECK (audi_cnt >= 0),
  CONSTRAINT chk_dbo_audi_acc   CHECK (audi_acc >= 0),
  CONSTRAINT chk_dbo_scrn_cnt   CHECK (scrn_cnt >= 0),
  CONSTRAINT chk_dbo_show_cnt   CHECK (show_cnt >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '일별 박스오피스 — 날짜마다 1~10위 (design 5.5, D2·D7)';

-- ---------------------------------------------------------------------
-- 5.6 members — 회원 (BR-15, RQ20)
--   관리자는 화면에서 가입한 뒤 UPDATE members SET role = 'ADMIN' WHERE login_id = ? 로 직접 지정
-- ---------------------------------------------------------------------
CREATE TABLE members (
  member_id      INT          NOT NULL AUTO_INCREMENT,
  login_id       VARCHAR(20)  NOT NULL,   -- 영문 소문자·숫자 4~20자 (서버 검사)
  password_hash  CHAR(60)     NOT NULL,   -- jBCrypt 해시는 늘 60자. 원문은 어디에도 저장 안 함
  nickname       VARCHAR(10)  NOT NULL,   -- 2~10자 (서버 검사)
  role           VARCHAR(10)  NOT NULL DEFAULT 'USER',
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (member_id),
  CONSTRAINT uq_mem_login_id UNIQUE (login_id),
  CONSTRAINT chk_mem_role CHECK (role IN ('USER', 'ADMIN'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '회원 (design 5.6)';

-- ---------------------------------------------------------------------
-- 5.7 watch_records — 관람 기록 (BR-12·13·14, RQ5·RQ9)
--   같은 영화를 여러 번 기록할 수 있어 번호 키. 수정·삭제는 늘 WHERE record_id = ? AND member_id = ?
--   저장할 때 같은 트랜잭션에서 그 영화의 찜을 지움 (BR-13)
-- ---------------------------------------------------------------------
CREATE TABLE watch_records (
  record_id   INT           NOT NULL AUTO_INCREMENT,
  member_id   INT           NOT NULL,
  movie_cd    CHAR(8)       NOT NULL,   -- 수정할 때 못 바꿈 (D10)
  -- 관람일: 개봉일 30일 전 ~ 오늘 (서버 검사 — 개봉일이 다른 표에 있어 CHECK로 못 함)
  watched_on  DATE          NOT NULL,
  -- 평점 1.0~5.0, 소수 첫째 자리 (D4). ⚠ 3.25는 오류 없이 3.3으로 반올림됨 → 서버 정규식이 먼저 막음 (EX-18)
  rating      DECIMAL(2,1)  NOT NULL,
  review      VARCHAR(100)  NULL DEFAULT NULL,   -- 한줄평 0~100자 (이모지도 한 글자)
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (record_id),
  -- 내 기록을 관람일 순으로 (FR-12), 리포트의 첫·마지막 관람일 (BR-10). member_id FK용 인덱스도 겸함
  INDEX ix_wr_member_watched (member_id, watched_on),
  -- 회원을 지우면 같이 지워짐 / 기록이 있는 영화는 못 지움 (D5). 이 FK가 "수집된 영화만 기록"(RQ10)을 지킴
  CONSTRAINT fk_wr_member FOREIGN KEY (member_id) REFERENCES members (member_id)
    ON DELETE CASCADE,
  CONSTRAINT fk_wr_movie FOREIGN KEY (movie_cd) REFERENCES movies (movie_cd)
    ON DELETE RESTRICT,
  CONSTRAINT chk_wr_rating CHECK (rating BETWEEN 1.0 AND 5.0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '관람 기록 — 평점 1.0~5.0 (design 5.7)';

-- ---------------------------------------------------------------------
-- 5.8 wishes — 보고 싶은 영화 (D9, BR-13·14, RQ19)
--   (회원, 영화)가 키 → "한 번만"이 키 자체로 지켜짐. 찜 끄기 = DELETE … WHERE member_id = ? AND movie_cd = ?
-- ---------------------------------------------------------------------
CREATE TABLE wishes (
  member_id   INT       NOT NULL,
  movie_cd    CHAR(8)   NOT NULL,
  created_at  DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,   -- 찜한 순 정렬
  PRIMARY KEY (member_id, movie_cd),
  CONSTRAINT fk_wi_member FOREIGN KEY (member_id) REFERENCES members (member_id)
    ON DELETE CASCADE,
  CONSTRAINT fk_wi_movie FOREIGN KEY (movie_cd) REFERENCES movies (movie_cd)
    ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '보고 싶은 영화(찜) (design 5.8, D9)';

-- ---------------------------------------------------------------------
-- 5.9 collect_logs — 수집 기록 (D12, BR-17, NFR-04)
--   다른 표와 연결 없음. 수집이 끝날 때 한 줄 넣음 (진행 중 줄이 남지 않게). "수집 중" 잠금으로 쓰지 않음
--   message에 인증키·비밀번호를 남기지 않는다
-- ---------------------------------------------------------------------
CREATE TABLE collect_logs (
  log_id        INT           NOT NULL AUTO_INCREMENT,
  trigger_type  VARCHAR(10)   NOT NULL,   -- trigger는 예약어 → trigger_type. ADMIN 관리자 수집 / AUTO 자동 보충
  from_dt       DATE          NOT NULL,
  to_dt         DATE          NOT NULL,
  started_at    DATETIME      NOT NULL,
  finished_at   DATETIME      NOT NULL,
  saved_days    INT           NOT NULL DEFAULT 0,
  skipped_days  INT           NOT NULL DEFAULT 0,
  failed_days   INT           NOT NULL DEFAULT 0,
  new_movies    INT           NOT NULL DEFAULT 0,
  message       VARCHAR(500)  NULL DEFAULT NULL,
  PRIMARY KEY (log_id),
  CONSTRAINT chk_cl_trigger_type  CHECK (trigger_type IN ('ADMIN', 'AUTO')),
  CONSTRAINT chk_cl_period        CHECK (from_dt <= to_dt),
  CONSTRAINT chk_cl_saved_days    CHECK (saved_days >= 0),
  CONSTRAINT chk_cl_skipped_days  CHECK (skipped_days >= 0),
  CONSTRAINT chk_cl_failed_days   CHECK (failed_days >= 0),
  CONSTRAINT chk_cl_new_movies    CHECK (new_movies >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '수집 기록 — 관리자 수집·자동 보충 결과 (design 5.9)';

-- 끝: 만든 표 확인
SHOW TABLES;
