# 객석 설계 문서

> 버전 0.21 (**A. 데이터베이스 확정**, P035 · 0.4 연결 주소 시간 제한 P075 · 0.5 공통 조각·인코딩 필터 P082 · 0.6 첫 주소 P090 · 0.7 오류 화면 P096) · requirements v1.1을 이어받는다 · AI 초안 → 사용자 검토 → 확정
> A절의 결정 근거(KOBIS 실측 K1~K28, 결정 D1~D16)는 `docs/db-design-review.md`. B절(백엔드)·C절(화면)은 아직 빈 틀
> 외부 Open API의 요청·응답과 서블릿 주소 목록은 `docs/api-spec.md`에 따로 둔다. 이 문서는 안쪽 구조를 다룬다.

## 1. 기술 구성
| 층 | 기술 · 버전 | 고른 이유 | 수업에서 배웠나 |
|---|---|---|---|
| IDE | Eclipse 4.40 (내장 Maven) | 수업과 같음 (P008 Q3) | 예 |
| 빌드 | Maven (war), `maven.compiler.release` 17 | 과제 요건, 실습 MyDiary pom 기준 | 예 (MyDiary) |
| WAS | Tomcat 11.0.25 | PC에 설치된 수업 환경 | 예 |
| 웹 | Servlet 6.1 · JSP 4.0 · JSTL 3.0 (`jakarta.*`, `@WebServlet`) | 과제 요건, Tomcat 11에 맞는 버전 | 예 (MyDiary) |
| JSON 파싱 | org.json | 수업과 같음 | 예 (DreamTour) |
| HTTP 호출 | HttpURLConnection | 수업과 같음 | 예 (DreamTour) |
| DB | MySQL 8.0 (3306) + mysql-connector-j 9.3.0 | 과제 요건 | 예 (Database·MyDiary) |
| 커넥션 | DriverManager (`DBUtil`) | 수업과 같음 | 예 |
| 설정 | `db.properties`·`api.properties` (저장소 밖) + `java.util.Properties` | 키·비밀번호를 코드에서 뺌 (P008 Q2) | 아니오 — 새 개념, `05_code-analysis.md`에 기록 |
| 화면 | Bootstrap 5.3.3 + Bootstrap Icons (CDN), JSP는 `WEB-INF/views` (P008 Q1) | 과제 요건, 수업과 같은 버전 | 예 (JSP 위치만 다름) |
| 차트 | Chart.js (CDN) — 흥행 추이·N일차 비교·취향 리포트 | 차별점 "곡선 겹쳐 보기" (PRD Q9, P018) | 아니오 — 새 개념, `05_code-analysis.md` |

## 2. 전체 구조 (MVC)
```
브라우저 ─▶ Servlet(Controller) ─▶ Service ─▶ DAO ─▶ MySQL
              │                     │
              │                     └─▶ ApiClient ─▶ 외부 Open API (JSON → DTO)
              └─ request에 담아 forward ─▶ JSP(View, JSTL·EL·Bootstrap)
```

## 3. 패키지 · 폴더 구조
```
src/main/java/com/boxoffice/
├─ controller/   *Servlet — 요청 받기, 파라미터 검사, forward/redirect
├─ service/      업무 규칙, 수집(API 호출 → 저장) 흐름, 트랜잭션 경계
├─ dao/          SQL 실행 (PreparedStatement). 01부터 연결은 service에서 받음
├─ dto/          테이블·API 응답·화면에 넘길 값을 담는 객체
├─ api/          외부 API 호출 + JSON 파싱
├─ filter/       인코딩(UTF-8), (04에서) 로그인 확인
└─ util/         DB 연결, 설정 읽기
src/main/resources/   db.properties·api.properties (Git 제외), *.properties.example
src/test/java/        확인용 main 클래스 (*Check)
src/test/resources/kobis/   KOBIS 응답 샘플 (Git 제외)
src/main/webapp/
├─ WEB-INF/views/     *.jsp (주소로 직접 못 엶) — common/ 공통 조각, admin/ 관리자
├─ WEB-INF/web.xml    오류 화면 연결만. Servlet·Filter는 @WebServlet·@WebFilter
└─ assets/            css/gaekseok.css · js/trend.js·compare.js · favicon.svg
db/                   001_init.sql, 002_allow_tied_rank.sql, db/test/
```

---

# A. 데이터베이스

## 4. ERD
표 9개 — KOBIS에서 오는 것 5개(영화 + 장르·국가·감독 + 일별 박스오피스), 회원이 만드는 것 3개(회원·관람 기록·찜), 운영 1개(수집 기록).

```mermaid
erDiagram
    movies ||--o{ movie_genres : "장르 1~5"
    movies ||--o{ movie_nations : "국가 1~3"
    movies ||--o{ movie_directors : "감독 0~3"
    movies ||--o{ daily_box_offices : "10위 안에 든 날"
    members ||--o{ watch_records : "관람 기록"
    movies ||--o{ watch_records : "본 영화"
    members ||--o{ wishes : "찜"
    movies ||--o{ wishes : "찜한 영화"
    collect_logs {
        int log_id PK
    }
    movies {
        char movie_cd PK
        varchar movie_nm
        date open_dt
        boolean detail_loaded
    }
    daily_box_offices {
        date target_dt PK
        char movie_cd PK
        tinyint rank_no
        int audi_cnt
        int audi_acc
        int scrn_cnt
    }
    members {
        int member_id PK
        varchar login_id UK
        char password_hash
        varchar role
    }
    watch_records {
        int record_id PK
        int member_id FK
        char movie_cd FK
        date watched_on
        decimal rating
    }
    wishes {
        int member_id PK
        char movie_cd PK
    }
```

**연결과 지울 때 (D5)**
| 부모 → 자식 | 관계 | 부모를 지우면 | 이유 |
|---|---|---|---|
| movies → movie_genres · movie_nations · movie_directors | 1 : N | 같이 지움 (`ON DELETE CASCADE`) | 영화의 일부라 혼자서는 뜻이 없음 |
| movies → daily_box_offices | 1 : N | **막음** (`RESTRICT`) | 수집 원본이 몰래 사라지면 안 됨 |
| movies → watch_records · wishes | 1 : N | **막음** | 회원이 남긴 기록 보호. 이 FK가 "수집된 영화만 기록"(RQ10)을 DB에서 지킴 |
| members → watch_records · wishes | 1 : N | 같이 지움 | 회원 소유. 탈퇴 기능은 없지만 테스트 회원을 DB에서 지울 때 깔끔 |
| collect_logs | 연결 없음 | — | 누가 수집했는지는 `trigger_type`으로 충분. "수집 중" 잠금으로도 쓰지 않음 — 서버가 꺼지면 잠금이 영원히 남음 (D12, BR-17은 서비스에서) |

**저장하지 않고 열 때 계산하는 값 (D6)** — 개봉 N일차·기준일·재개봉 여부(BR-06), 돌파일(BR-09), 10위 안 일수·최고 순위·최대 스크린(FR-07), 종료 임박(BR-08), 취향 통계(BR-10·11). 재개봉 판정이 "수집 기간 안에서 처음 10위에 든 날"이라 수집 기간이 늘면 값이 바뀜 → 저장하면 어긋남. 데이터도 2025-01 이후 약 7,000줄로 작음.

## 5. 표 정의

### 5.0 모든 표에 공통
- 엔진 InnoDB (FK·트랜잭션), 문자셋 `utf8mb4`, 정렬 규칙 `utf8mb4_0900_ai_ci` — 대소문자 무시 비교라 제목 검색(BR-16)이 따로 처리 없이 대소문자를 무시함
- 이름: 표는 수업처럼 **복수형 snake_case**(`members`), 칸도 snake_case. DTO는 camelCase — 대응은 `api-spec.md` C절
- MySQL 8 예약어 피하기: 순위 `rank` → `rank_no`, 수집 방식 `trigger` → `trigger_type`
- `movie_cd`는 어느 표에서나 `CHAR(8)` (FK는 양쪽 타입·문자셋이 같아야 만들어짐)
- 시각 칸은 `DATETIME`, 날짜 칸은 `DATE`. 시간대 Asia/Seoul (6절 연결 주소)
- CHECK 제약 (D15): MySQL 8.0.16부터 실제로 검사함 (이 PC 8.0.46). 서버의 입력 검사가 먼저고, CHECK는 코드 실수를 막는 마지막 방어선
- KOBIS 문자열은 저장 전에 앞뒤 공백 제거, 비면 NULL (EX-28)

### 5.1 `movies` — 영화
| 칸 | 타입 | NULL | 기본값 | 제약 | 설명 | KOBIS 원본 |
|---|---|---|---|---|---|---|
| movie_cd | CHAR(8) | X | | **PK** | 영화 코드 (실측 830줄 모두 숫자 8자리) | `movieCd` |
| movie_nm | VARCHAR(300) | X | | | 제목, 공백 제거. 상세를 받으면 상세 제목으로 (D13). 실측 최대 106자 | 박스오피스·상세 `movieNm` |
| movie_nm_en | VARCHAR(300) | O | NULL | | 영어 제목 | 상세 `movieNmEn` |
| open_dt | DATE | O | NULL | | 개봉일. 박스오피스 값, 비어 있을 때만 상세 값 (D11 — 실측에서 둘이 다른 경우 0편) | 박스오피스 `openDt`(`2026-11-18`) / 상세 `openDt`(`20261118`) |
| prdt_year | SMALLINT | O | NULL | | 제작 연도 | `prdtYear` |
| show_tm | SMALLINT | O | NULL | | 상영 시간(분) | `showTm` |
| type_nm | VARCHAR(20) | O | NULL | | 장편/단편 | `typeNm` |
| prdt_stat_nm | VARCHAR(20) | O | NULL | | 개봉/기타 | `prdtStatNm` |
| watch_grade_nm | VARCHAR(50) | O | NULL | | 관람 등급 — 심의 목록의 **마지막** 것 (D14) | `audits[-1].watchGradeNm` |
| detail_loaded | BOOLEAN | X | FALSE | | 상세를 받았나. FALSE면 다음 수집 때 다시 시도 (BR-04) | — |
| created_at | DATETIME | X | CURRENT_TIMESTAMP | | 처음 저장한 시각 | — |
| updated_at | DATETIME | X | CURRENT_TIMESTAMP, 바뀔 때 갱신 | | 상세를 받은 시각 등 | — |

- **어떻게 생기나**: 박스오피스에 처음 나온 영화는 박스오피스 값(코드·제목·개봉일)으로 **기본 줄**을 먼저 넣고(`detail_loaded=FALSE`), 상세를 받으면 나머지 칸을 채운다. 박스오피스 줄이 이 표를 FK로 가리키므로 기본 줄이 먼저 있어야 함
- 상세를 받는 일은 한 트랜잭션: 자식 표 3개의 그 영화 줄을 지우고 다시 넣기 → 이 줄 갱신 → `detail_loaded=TRUE` (D1). 도중에 실패하면 모두 되돌려 FALSE로 남음
- 인덱스: PK만. 영화는 수백 편이라 제목 `LIKE '%…%'`(인덱스를 못 씀)도 충분히 빠름

### 5.2 `movie_genres` · 5.3 `movie_nations` · 5.4 `movie_directors` — 영화의 장르·국가·감독 (D1)
세 표의 모양이 같다 (이름 칸만 다름).

| 칸 | 타입 | NULL | 제약 | 설명 | KOBIS 원본 |
|---|---|---|---|---|---|
| movie_cd | CHAR(8) | X | **PK①**, FK → movies (CASCADE) | 영화 | — |
| genre_nm / nation_nm / director_nm | VARCHAR(20) / VARCHAR(30) / VARCHAR(50) | X | **PK②** | 장르 / 국가 / 감독 이름 (D16, 실측 최대의 2배 이상) | `genres[].genreNm` / `nations[].nationNm` / `directors[].peopleNm` |
| seq | TINYINT | X | | KOBIS가 준 순서 (1부터). 첫 장르는 포스터 대신 쓰는 장르 아이콘·색, 첫 국가는 한국/외국 구분에 씀 | 배열 순서 |

- 쉼표 문자열 대신 표로 나눈 이유: 실측 영화의 47%가 장르 2개 이상(최대 5개) → 장르 필터 `EXISTS (… genre_nm = ?)`, 리포트 장르 집계 `GROUP BY`를 SQL로 바로 할 수 있음
- 감독은 KOBIS가 사람 코드를 주지 않아 **이름으로만** 구분 (동명이인 구분 불가 — 보고서 "한계"). 감독 0명 영화(실측 6%)는 줄이 없음
- 한 영화 안에 같은 이름이 두 번 오면 PK 중복 → Java에서 겹치는 값을 걸러서 넣음 (실측 0건이지만 대비)

### 5.5 `daily_box_offices` — 일별 박스오피스 (D2·D7)
| 칸 | 타입 | NULL | 기본값 | 제약 | 설명 | KOBIS 원본 |
|---|---|---|---|---|---|---|
| target_dt | DATE | X | | **PK①** | 박스오피스 날짜 | 요청한 `targetDt` |
| movie_cd | CHAR(8) | X | | **PK②**, FK → movies (RESTRICT) | 영화 | `movieCd` |
| rank_no | TINYINT | X | | INDEX(target_dt, rank_no), CHECK 1~10 | 순위. **공동 순위가 있을 수 있음**(2026-06-24 공동 2위 — 001의 UNIQUE를 002에서 일반 인덱스로, P109). `rnum`은 저장 안 함 | `rank` |
| rank_inten | SMALLINT | X | | | 전날 대비 순위 변동 (실측 −6 ~ +54) | `rankInten` |
| rank_old_and_new | CHAR(3) | X | | CHECK `NEW`/`OLD` | 신규 진입 | `rankOldAndNew` |
| audi_cnt | INT | X | | CHECK ≥ 0 | 그날 관객 | `audiCnt` |
| audi_inten | INT | O | NULL | | 전날 대비 관객 증감 | `audiInten` |
| audi_change | DECIMAL(9,1) | O | NULL | | 전날 대비 관객 증감률(%) — 실측 최대 101,420.7 | `audiChange` |
| audi_acc | INT | X | | CHECK ≥ 0 | 누적 관객 (재개봉작은 첫 개봉 포함, 실측 최대 1,689만) | `audiAcc` |
| scrn_cnt | INT | X | | CHECK ≥ 0 | 스크린 수 — 종료 임박(BR-08) 재료 | `scrnCnt` |
| show_cnt | INT | X | | CHECK ≥ 0 | 상영 횟수 | `showCnt` |
| sales_amt | **BIGINT** | O | NULL | | 그날 매출 — 실측 최대 96.9억으로 INT(약 21억)를 넘음 | `salesAmt` |
| sales_share | DECIMAL(4,1) | O | NULL | | 매출 점유율(%) | `salesShare` |
| sales_acc | BIGINT | O | NULL | | 누적 매출 (실측 최대 1,630억) | `salesAcc` |
| collected_at | DATETIME | X | CURRENT_TIMESTAMP | | 받은 시각 | — |

- **안 두는 칸**: 제목(영화 표와 JOIN — 두 곳에 두면 어긋남), `rnum`, `salesInten`·`salesChange`(전날 줄로 계산 가능)
- **중복 수집 막기 (D3)**: 서비스가 먼저 `SELECT COUNT(*) … WHERE target_dt = ?`로 그 날짜가 있는지 보고 건너뜀. 관리자 수집과 자동 보충(FR-02)이 같은 날짜를 동시에 넣어 PK 중복이 나면 그 날짜는 되돌리고 "건너뜀"으로 처리. 한 날짜의 10줄은 한 트랜잭션 (BR-05) → 줄이 있으면 늘 10줄(실측 83일 모두 10줄)이라 날짜 표를 따로 두지 않음
- **인덱스**: PK(target_dt, movie_cd) — 날짜별 화면(FR-04). **(movie_cd, target_dt)** 인덱스 추가 — 영화 상세 추이·N일차 비교·돌파일·처음 10위 날처럼 영화 기준으로 날짜순 조회(FR-07~09). 이 인덱스가 FK용 인덱스도 겸함
- 지우지 않음 (수집 원본)

### 5.6 `members` — 회원
| 칸 | 타입 | NULL | 기본값 | 제약 | 설명 |
|---|---|---|---|---|---|
| member_id | INT | X | AUTO_INCREMENT | **PK** | 회원 번호 |
| login_id | VARCHAR(20) | X | | **UNIQUE** | 아이디 (영문 소문자·숫자 4~20자, BR-15) |
| password_hash | CHAR(60) | X | | | jBCrypt 해시 (늘 60자). 비밀번호 원문은 어디에도 저장 안 함 |
| nickname | VARCHAR(10) | X | | | 닉네임 2~10자 |
| role | VARCHAR(10) | X | `'USER'` | CHECK `USER`/`ADMIN` | 권한. 관리자는 가입 뒤 DB에서 직접 바꿈 (BR-15) |
| created_at | DATETIME | X | CURRENT_TIMESTAMP | | 가입 시각 |

- 비밀번호는 영문·숫자·특수문자만 8~64자 (RQ20) — jBCrypt가 72바이트까지만 보기 때문
- 지울 때: 화면 기능 없음. DB에서 지우면 관람 기록·찜도 같이 지워짐

### 5.7 `watch_records` — 관람 기록
| 칸 | 타입 | NULL | 기본값 | 제약 | 설명 |
|---|---|---|---|---|---|
| record_id | INT | X | AUTO_INCREMENT | **PK** | 기록 번호 (같은 영화를 여러 번 기록할 수 있어 회원+영화로는 못 가리킴, RQ5) |
| member_id | INT | X | | FK → members (CASCADE) | 누구의 기록 |
| movie_cd | CHAR(8) | X | | FK → movies (RESTRICT) | 본 영화 — 수정할 때 못 바꿈 (D10) |
| watched_on | DATE | X | | | 관람일 (개봉일 30일 전 ~ 오늘, 서버에서 검사 — 개봉일이 다른 표에 있어 CHECK로는 못 함) |
| rating | DECIMAL(2,1) | X | | CHECK 1.0~5.0 | 평점, 소수 첫째 자리 (D4). ⚠️ 3.25를 넣으면 MySQL이 **오류 없이 3.3으로 반올림** → 서버가 먼저 정규식으로 막음 (EX-18) |
| review | VARCHAR(100) | O | NULL | | 한줄평 0~100자 (이모지 포함 글자 수) |
| created_at | DATETIME | X | CURRENT_TIMESTAMP | | 등록 시각 |
| updated_at | DATETIME | X | CURRENT_TIMESTAMP, 바뀔 때 갱신 | | 수정 시각 |

- 인덱스: (member_id, watched_on) — 내 기록을 관람일 순으로(FR-12), 리포트의 내 첫·마지막 관람일(BR-10). movie_cd는 FK용 인덱스가 자동으로 생김
- 수정·삭제는 늘 `WHERE record_id = ? AND member_id = ?` (BR-14) — 남의 번호면 0줄 → 404 (EX-15)
- 기록을 저장할 때 같은 트랜잭션에서 그 영화의 찜을 지움 (BR-13)

### 5.8 `wishes` — 보고 싶은 영화 (D9)
| 칸 | 타입 | NULL | 기본값 | 제약 | 설명 |
|---|---|---|---|---|---|
| member_id | INT | X | | **PK①**, FK → members (CASCADE) | 누가 |
| movie_cd | CHAR(8) | X | | **PK②**, FK → movies (RESTRICT) | 어떤 영화를 |
| created_at | DATETIME | X | CURRENT_TIMESTAMP | | 찜한 시각 (찜한 순 정렬) |

- 번호 칸 없이 (회원, 영화)가 키 → "한 번만"(BR-13·EX-19)이 키 자체로 지켜지고, 찜 끄기 `DELETE … WHERE member_id = ? AND movie_cd = ?`가 곧 "자기 것만"(BR-14)
- 이미 본 영화도 다시 찜할 수 있음 (RQ19)

### 5.9 `collect_logs` — 수집 기록
| 칸 | 타입 | NULL | 기본값 | 제약 | 설명 |
|---|---|---|---|---|---|
| log_id | INT | X | AUTO_INCREMENT | **PK** | 기록 번호 |
| trigger_type | VARCHAR(10) | X | | CHECK `ADMIN`/`AUTO` | 관리자 수집 / 화면을 열 때 자동 보충 |
| from_dt · to_dt | DATE | X | | CHECK from_dt ≤ to_dt | 요청한 기간 |
| started_at · finished_at | DATETIME | X | | | 시작·끝 시각 — 수집이 **끝날 때 한 줄** 넣음 (진행 중 줄이 남지 않게) |
| saved_days · skipped_days · failed_days | INT | X | 0 | CHECK ≥ 0 | 저장한 날 / 이미 있어 건너뛴 날 / 실패한 날 |
| new_movies | INT | X | 0 | CHECK ≥ 0 | 새로 상세를 받은 영화 수 |
| message | VARCHAR(500) | O | NULL | | 실패 이유 요약 (errorCode 등). **인증키·비밀번호는 남기지 않음** (NFR-04) |

- 인덱스: PK만 (최근 기록을 번호 역순으로)

## 6. 스키마 바꾸기 규칙
- `db/001_init.sql`, `db/002_….sql`처럼 번호를 붙여 쌓는다. 이미 실행한 파일은 고치지 않고 새 파일을 더한다
- `001_init.sql` (다음 요청 단위): `CREATE DATABASE boxoffice` (utf8mb4) → 표를 FK 순서대로 — movies → movie_genres·movie_nations·movie_directors → daily_box_offices → members → watch_records·wishes → collect_logs. **DROP은 넣지 않는다**
- 표를 지우거나 데이터를 지우는 스크립트는 따로 두고, 실행하기 전에 사용자에게 확인 (CLAUDE.md)
- 관리자 지정: 화면에서 가입한 뒤 `UPDATE members SET role = 'ADMIN' WHERE login_id = ?`를 직접 실행 (비밀번호 해시를 SQL에 적지 않기 위해)
- DB 이름 `boxoffice`, 계정은 수업처럼 root (D8). 비밀번호는 `db.properties`(Git 제외)
- 연결 주소: `jdbc:mysql://localhost:3306/boxoffice?characterEncoding=UTF-8&connectionTimeZone=Asia/Seoul&connectTimeout=5000` — 시간대를 맞추지 않으면 DATE가 하루 밀릴 수 있음 (`serverTimezone`은 같은 뜻의 옛 이름). `connectTimeout`은 연결을 5초까지만 기다림 (0.4, P075)

---

# B. 백엔드

## 7. 클래스별 책임
| 층 | 클래스 | 책임 | 주요 메서드 | 쓰는 곳 |
|---|---|---|---|---|
| util | `ApiConfig` | KOBIS 키를 한 번 읽음 | `getKobisKey` · `getSetupError` | KobisClient |
| api | `KobisClient` | 호출, 시간 제한, `faultInfo` 확인 | `getDailyBoxOffice` · `getMovieInfo` | CollectService |
| api | `KobisParser` | JSON → DTO, 값 검사 | `parseDaily` · `parseMovie` | CollectService |
| api | `KobisException` | 실패 종류와 우리 문구 (원래 예외는 안 넘김) | `getKind` · `isFatal` | 〃 |
| dao | `MovieDao` · `BoxOfficeDao` · `CollectLogDao` | 서비스가 준 연결로 SQL | `insertBasic` · `updateDetail` · `findGenres` · `findDirectors` / `existsDate` · `insertAll` · `findByDate` · `findFirstDay` · `findLastDay` / `insert` · `findRecent` | CollectService, BoxOfficeService |
| service | `CollectService` | 기간 수집·자동 보충, 트랜잭션, 동시에 하나 | `collect` · `fillDay`·`fillRecent`(→ `FillResult`) · `getStatus` | CollectServlet, BoxOfficeService |
| service | `RetryGuard` | 자동 보충이 실패하면 10분 쉬기 (E3) | `isResting` · `failed` · `succeeded` | CollectService |
| service | `BoxOfficeService` | 볼 날짜 정하기 → 없으면 받기 → 10줄에 공동·N일차·역주행·전날 비교를 붙여 `BoxOfficePage` 하나로 | `load` · `isComeback` | HomeServlet, BoxOfficeServlet |
| service | `ReleaseDay` | 개봉 N일차 (BR-06), 재개봉의 이번 첫날(F9). DB를 안 쓰는 계산 | `of` · `isReissue` · `reissueStart` · `getText` | BoxOfficeService, MovieService, (06) |
| service | `MovieService` | 영화 찾기(세기 → 20편), 상세(숫자 4개·10위 밖 구간) | `list` · `detail` | MovieListServlet, MovieDetailServlet |
| service | `MilestoneRule` | 관객 돌파 계산 (BR-09). DB를 안 쓰고 흥행 추이를 읽음 | `of` | MovieService, CompareService |
| service | `CompareService` | 코드 다듬기, N일차로 맞추기, 예시 | `load` · `toMovie` · `fillTables` | CompareServlet |
| controller | `CollectServlet` | 검사 → 수집 → redirect | `doGet` · `doPost` | `/admin/collect` |
| controller | `HomeServlet` · `BoxOfficeServlet` | 서비스 호출 → `box`(또는 `dbError` + 500) → forward | `doGet` | `/` · `/boxoffice` |
| controller | `MovieListServlet` · `MovieDetailServlet` | 값 받기 → 서비스 → forward / 없는 영화 404 | `doGet` | `/movies` · `/movies/detail` |
| controller | `CompareServlet` | 값 받기 → 서비스 → forward | `doGet` | `/compare` |
| dao | `MemberDao` | members 찾기·넣기 (role은 DB 기본값) | `findByLoginId` · `insert` · `lock`(05, 회원 줄 잠금) | MemberService |
| service | `MemberService` | 입력 검사, 해시, 가입·로그인 | `check` · `join` · `login` | JoinServlet, LoginServlet |
| controller | `JoinServlet` · `LoginServlet` · `LogoutServlet` | 화면 / 처리 뒤 redirect | `doGet` · `doPost` | `/join` · `/login` · `/logout` |
| filter | `LoginFilter` | `/my/*`·`/admin/*` 로그인·권한 확인, 보려던 주소 기억 | `doFilter` | 회원·관리자 화면 모두 |
| filter | `NoStoreFilter` | 화면 응답에 `Cache-Control: no-store` (`/assets/` 빼고) | `doFilter` | 모든 주소 (W1) |
| dao | `WatchRecordDao` · `WishDao` | 관람 기록·찜. 한 건은 늘 회원 조건과 함께 | `findMine` · `existsSameDay` · `fillMine` … | WatchService, WishService |
| service | `WatchService` | 입력 검사, 저장(찜 지우기와 한 트랜잭션), 관람 시점 | `check` · `add` · `update` · `list` · `mine` | Watch·MovieDetail 서블릿 |
| service | `WishService` | 켜기·끄기·목록 | `add` · `remove` · `list` | WishServlet |
| service | `EndingRule` | 종료 임박 판단(BR-08) — DB 없이 계산만 | `apply` · `basisText` · `staleText` · `URGENT` | WishService |
| dao | `ReportDao` | 내 영화와 마지막 평점, 장르·국가·감독, 기간의 대중 장르 합 | `findLastRatings` · `findPublicGenres` … | ReportService |
| service | `ReportRule` · `ReportService` | 리포트 계산(BR-10·11) — 계산은 DB 없이 / 읽어서 넘김 | `build` · `publicPeriod` · `load` | ReportServlet |
| controller | `ReportServlet` | `/my/report` GET | `doGet` | 회원 |
| service | `GenreShare` | 장르 비율·"그 밖" — 08 리포트와 09 통계가 같이 씀 | `fractions` · `foldRest` | ReportRule, StatsRule |
| dao·service | `StatsDao` · `StatsRule` · `StatsService` | 월별 합계·롱런 / 기간 다듬기·막대 폭·표시 / 읽어서 넘김 | `findMonths` · `findLongRuns` · `pickMonth` · `load` | StatsServlet |
| controller | `StatsServlet` | `/stats` GET, 누구나 | `doGet` | — |
| controller | `WatchListServlet` · `WatchEditServlet` · `WatchDeleteServlet` · `WishServlet` · `MyMovieServlet` | 화면 / 처리 뒤 redirect | `doGet` · `doPost` | `/my/…` |
| controller | `MyPage` | 회원 번호·번호 다듬기·한 번 안내(되돌릴 찜 포함)·보던 쪽을 서블릿들이 같이 씀 | `memberId` · `id` · `flash` · `listUrl` | 위 서블릿들 |

## 8. 외부 API 수집 흐름
1. 언제 — 관리자 기간 수집(U-02), 홈·날짜별을 열 때 없는 날짜 보충(`fillDay`, U-03·U-04). 보충하는 날짜는 저장된 가장 이른 날부터(E2). 고르지 않은 화면은 마지막 날을 먼저 받고, 되면 최근 7일의 빈 날도(`fillRecent`, S1) — 하나라도 실패하거나 20초가 넘으면 멈춤
2. 받을 수 있는 날짜인지 — 2025-01-01 ~ 마지막 날(낮 12시 전에는 그저께, `CollectService.lastDay`, BR-02·03). 날짜가 이미 있으면 부르지 않고 건너뜀 (BR-01)
3. 요청 — `https`, 키는 `api.properties`, 연결 5초·읽기 10초, 호출 사이 0.2초, 다른 주소로 돌려보내면 따라가지 않음
4. HTTP 상태 → `faultInfo` → 파싱. 10줄이 아니거나 값 하나라도 이상하면 그 날짜 전체 실패
5. 저장 — 하루 10줄(+ 새 영화 기본 줄)이 트랜잭션 하나, 영화 상세는 영화마다 트랜잭션 하나. KOBIS를 기다리는 동안 DB 연결을 잡지 않음
6. 실패 — 그 날만 실패로 두고 계속. 키·`faultInfo` 문제는 바로, 연결·내용 실패는 3일 연속이면 멈춤. 상세는 `detail_loaded=FALSE`로 남아 다음 관리자 수집 때 다시(상세 연결이 3번 이어서 끊기면 남은 상세는 이번에 시도하지 않고 화면에 알림, R5). 자동 보충이 실패하면 `RetryGuard`가 10분 동안 다시 부르지 않게 함 — 연결·키·거절은 모든 날짜, 내용·저장 문제는 그 날짜만, 어느 날짜든 받으면 풀림(E3)
7. 끝나면 `collect_logs` 한 줄. DB 자체가 끊기면 기록도 못 남기고 화면에 안내

## 9. 공통 처리
- 인코딩: 필터로 요청·응답 UTF-8 — `filter/EncodingFilter` `@WebFilter("/*")`, `setCharacterEncoding`만 하고 응답 형식(contentType)은 건드리지 않음 (CSS·JS가 HTML로 나가지 않게). 서버 설정(Tomcat `conf/web.xml`)을 막아도 POST 한글이 지켜지는 것을 확인 (0-4, P083–P084)
- 깨진 주소 글자(`%zz`): 필터가 `getParameterMap()`을 먼저 불러 보고 깨졌으면 `sendError(400)` — JSP 안에서 처음 꺼내다 나면 500이 됨 (S9, P121)
- 입력 검사: Servlet에서, 실패하면 폼으로 돌아가 값 유지 + 안내
- 오류 화면: `WEB-INF/web.xml`(`metadata-complete="false"` — true면 `@WebServlet`·`@WebFilter`가 무시됨)의 error-page로 400·403·404·405·500·`java.lang.Throwable`을 `WEB-INF/views/error.jsp` 하나로. 상태 코드는 그대로, 화면에는 "오류 N" + 404 "찾는 페이지가 없어요." / 403 "권한이 없어요." / 그 밖 "문제가 생겼어요."(W6, 전에는 "~습니다") + [홈으로]만 — 버전·예외 이름·스택 없음 (0-6, P094–P096). Servlet이 `setStatus(500)` 후 직접 forward하는 경우(홈 DB 오류)는 error-page로 가지 않고 그 화면 안 안내. 한계: `/%`처럼 Tomcat이 앱에 넘기기 전에 거절하는 주소는 Tomcat 기본 화면(버전 보임) — 서버 설정 몫
- 회원이 무엇을 저장할 때(기록·찜)는 트랜잭션 안에서 **회원 줄을 먼저 잠근다**(`MemberDao.lock`, `SELECT … FOR UPDATE`) — 같은 회원의 저장은 한 번에 하나씩. 회원 줄이 없으면(로그인 뒤 지워짐) 로그아웃시킨다. 순서: 잠금 → 같은 날 확인 → 넣기 → 찜 지우기 → commit (05)
- 로그: [무엇을 남기고 무엇은 남기지 않나 — 인증키·비밀번호 금지]
- 로그인: 세션 속성 이름 **`loginMember`** (P082) — 값은 `LoginMember`(번호·아이디·닉네임·역할만, 04). `LoginFilter`가 `/my/*`·`/admin/*`을 요청마다 확인하고 `no-store`(그 밖의 화면은 `NoStoreFilter`, W1). 막을 때 `/login?need=1`로 보내고, 이 표시 없이 `/login`·`/join`을 열면 보려던 주소를 지움(W2). 깨진 해시는 없는 회원으로 다룸(W5). 로그인하면 세션 번호를 바꿈, 로그아웃은 POST. 쿠키 `HttpOnly`·`SameSite=Lax`, 세션 30분(`web.xml`). 한계: 다른 사이트 요청을 막는 토큰 없음, 로그인 횟수 제한 없음, 로그인 중 바뀐 권한은 다시 로그인해야 반영

---

# C. 화면 (JSP)

## 9.5 화면 시안 → JSP 절차 (P010)
1. Claude Design으로 주요 화면 틀 시안 (Bootstrap 5.3 기준으로 요청) → 캡처 `records/screenshots/D01-…png`
2. 시안 확정 → 아래 11절 "화면별 요소"에 반영
3. JSP 요청 단위마다 AI가 "시안 요소 → Bootstrap 컴포넌트·클래스" 대응표를 계획에 먼저 보여 줌 → 승인 → 작성 → 시안과 나란히 캡처 비교
4. Bootstrap으로 똑같이 안 되는 부분은 대안을 골라 결정하고 변경 기록에 남김

## 10. 화면 구성 · 사용자 동선
| 주소 | JSP | 하는 일 | 권한 |
|---|---|---|---|
| `/` (`HomeServlet`, `@WebServlet("")`) | `home.jsp` | 가장 최근 박스오피스 — 1위 띠, TOP 10, 전날과 달라진 순위. 주소가 `"/"`가 아니라 `""` — 정적 파일·없는 주소를 가로채지 않게 | 누구나 |
| `/boxoffice?date=` (`BoxOfficeServlet`) | `boxoffice.jsp` | 고른 날의 박스오피스, 이전·다음 날, 전날과 달라진 순위 | 누구나 |
| `/movies` (`MovieListServlet`) | `movies.jsp` | 검색·필터·정렬·쪽 | 누구나 |
| `/movies/detail?code=` (`MovieDetailServlet`) | `movie-detail.jsp` | 정보, 숫자 4개, 흥행 추이 차트·표 | 누구나 |
| `/compare?codes=` (`CompareServlet`) | `compare.jsp` | 2~3편을 개봉 N일차로 비교, 돌파까지 걸린 날 | 누구나 |
| `/join` · `/login` · `/logout` | `member/join.jsp` · `member/login.jsp` | 가입·로그인 / 로그아웃은 POST | 누구나 |
| `/my/watched` (`WatchListServlet`) | `my/watched.jsp` | 내 관람 기록 20개씩, 관람 시점 | 회원 |
| `/my/watched/edit?id=` · `?code=` · `?find=` (`WatchEditServlet`) | `my/watch-edit.jsp` | 고치기 · 새로 쓰기 · 영화 고르기 | 회원 |
| `/my/watched/delete?id=` (`WatchDeleteServlet`) | `my/watch-delete.jsp` | 지우기 확인(GET) / 지우기(POST) | 회원 |
| `/my/wish` (`WishServlet`) | `my/wish.jsp` | 보고 싶은 영화 / 담기·빼기(POST) | 회원 |
| `/my/movie?code=` (`MyMovieServlet`) | — | 로그인하고 영화 상세로 돌아옴 | 회원 |
| `/my/report` (`ReportServlet`) | `my/report.jsp` | 내 취향 리포트 — 5편 미만이면 빈 상태 | 회원 |
| `/stats?month=` (`StatsServlet`) | `stats.jsp` | 월별 관객, 장르 점유율, 롱런 TOP 10 | 누구나 |
| `/admin/collect` (`CollectServlet`) | `admin/collect.jsp` | 저장 현황, 기간 수집, 결과, 최근 기록 10줄 | 관리자 (로그인 없으면 로그인 화면, USER는 403) |
| (오류) | `error.jsp` | 400·403·404·405·500·잡지 않은 예외 | 누구나 |

## 11. 화면별 요소
| JSP | request로 받는 값 | 폼·파라미터 | JSTL 사용 | Bootstrap 컴포넌트 |
|---|---|---|---|---|
| `admin/collect.jsp` | `status`·`logs`/`dbError`, `fromError`·`toError`, `collectResult`·`collectError`, `firstDay`·`lastDay`(+Text), `maxDays` | POST `from`·`to` (`yyyy-MM-dd`) | `c:choose`·`c:if`·`c:forEach`·`c:out`, `fmt:formatNumber` | table, form-control, spinner-border, 격자(row·col) |
| `home.jsp` | `box` / `dbError` | — | `c:choose`·`c:if`·`c:out`, `jsp:include` | container, 여백·글자 굵기 클래스. 띠·표는 `gaekseok.css` |
| `boxoffice.jsp` | `box` / `dbError` | GET `date` (`yyyy-MM-dd`) | 〃 | form-control, spinner-border, visually-hidden |
| `movies.jsp` | `list` / `dbError` | GET `q`·`genre`·`nation`·`year`·`sort`·`page` | `c:forEach`·`c:choose`·`c:out` | form-select, form-control, stretched-link |
| `movie-detail.jsp` | `detail`·`my`(로그인했을 때) / `dbError` | GET `code` | `c:forEach`(`varStatus`) | 탭은 직접(`trend.js`), Chart.js 4.4.4 |
| `compare.jsp` | `cmp` / `dbError` | GET `codes`·`metric`·`add` | `c:forEach`·`c:set`·`c:choose` | form-control, stretched-link, Chart.js 4.4.4 |
| `member/join.jsp` | `form` / `dbError` | POST `loginId`·`password`·`password2`·`nickname` | `c:choose`·`c:if`·`c:out` | form-control |
| `member/login.jsp` | `hasBack`·`loginError`·`loginId` / `dbError` | POST `loginId`·`password` | 〃 | form-control |
| `my/watched.jsp` | `watch`·`myFlash` / `dbError` | GET `page` | `c:forEach`·`c:choose` | visually-hidden |
| `my/watch-edit.jsp` | `record`·`form`·`yearText`·`openText`·`minDay`·`maxDay` 또는 `q`·`found`·`rows` / `dbError` | POST `id` 또는 `code`, `day`·`rating`·`review` / GET `find` | 〃 | form-control |
| `my/watch-delete.jsp` | `record`·`dayText`·`yearText` / `dbError` | POST `id` | 〃 | — |
| `my/wish.jsp` | `wishes`·`myFlash` / `dbError` | POST `action`·`code`·`from` | 〃 | visually-hidden |
| `my/report.jsp` | `report` / `dbError` | — | `c:forEach`·`c:choose`·`c:if` | — (막대는 CSS 폭) |
| `stats.jsp` | `stats` / `dbError` | GET `month`(yyyy-MM) | `c:forEach`(`varStatus`)·`c:choose` | form-select |
| `error.jsp` | `jakarta.servlet.error.status_code` (Tomcat이 담음) | — | `c:choose` (403 / 404 / 그 밖) | — |

- **공통 조각 (0-4, P081–P082)** — `WEB-INF/views/common/`, `<jsp:include>` + `<jsp:param>`으로 끼움. 조각마다 `pageEncoding="UTF-8"` 필수(빠지면 그 조각의 한글만 깨짐, Z4)

| 조각 | 받는 값 (`jsp:param`) | 하는 일 | Bootstrap·스타일 |
|---|---|---|---|
| `header.jsp` | `title` (없으면 "객석") | `<!DOCTYPE>`·`<html lang="ko">`·`<head>`(CSS 4개, favicon `assets/favicon.svg`)·`<body>` 열기. 탭 제목 "{title} — 객석" | Bootstrap 5.3.3 CSS, Bootstrap Icons 1.11.3, Pretendard v1.3.9 dynamic-subset, `assets/css/gaekseok.css` |
| `navbar.jsp` | `menu` (`boxoffice`·`movies`·`compare`·`stats`), 검색어 `q`는 주소에서 | 1줄: 글자 로고·검색창(GET `/movies?q=`)·내 메뉴(`sessionScope.loginMember`로 로그인/회원가입 ↔ 내 영화·로그아웃). 2줄: 주 메뉴 4개, 현재 메뉴 보라 굵게 + `aria-current` | `collapse d-lg-flex`(모바일은 돋보기·햄버거 버튼으로 펼침), `input-group`, `dropdown`, `nav` |
| `rank-table.jsp` (02) | 없음 — request의 `box` | 순위표 + 범례, 제목은 상세로 잇는 링크(칸 전체). 768px 미만에서는 누적·스크린 칸을 숨기고 같은 값을 작은 글자로 | `gs-rank`, visually-hidden |
| `rank-changes.jsp` (02) | `heading` | 새로 진입 / 10위 밖으로. 전날 자료가 있을 때만 끼움 | `gs-changes`(CSS grid) |
| `footer.jsp` | 없음 | 출처 문구 + KOBIS 링크(FR-19) + 과제 안내 한 줄, Bootstrap JS, `</body></html>` 닫기 | `mt-auto`(본문이 짧아도 바닥에), bootstrap.bundle 5.3.3 |

- 디자인 규칙은 `assets/css/gaekseok.css` 한 파일 — Bootstrap CSS 변수(글꼴·글자색·링크색·선 색·모서리 0)를 덮어쓰고, 시안 Home3·HomeMobile3의 높이·선·바탕 수치만 더함. 폭 1200px, 큰 화면 기준 992px(lg)
- 메뉴 주소는 `spec/00_overview` 임시 주소 — api-spec B절에서 확정
- 상태 화면: 데이터 없음 · 외부 API 실패는 `gs-empty`(빈 상태)와 `gs-notice`(다른 날짜를 보여 줄 때 한 줄) — 02. 검색 결과 없음은 03에서
- 처음 여는 날짜는 KOBIS를 기다리므로 0.3초 넘게 걸릴 때만 "불러오고 있어요" 문장 — `gs-pending`(01과 같은 모양)

---

## 12. 데이터 흐름 (대표 기능 1~2개)
**기간 수집 (01)**
```
POST /admin/collect (from, to)
 → CollectServlet   접속 주소·형식·범위 검사 → 틀리면 400 + 같은 화면
 → CollectService   한 번에 하나(AtomicBoolean) → 날짜마다 반복
     있는 날짜? BoxOfficeDao.existsDate → 건너뜀
     KobisClient(https, 5초/10초, 0.2초 간격) → KobisParser → DTO 10줄
     [트랜잭션] MovieDao.insertBasic + BoxOfficeDao.insertAll
     상세 없는 영화 → KobisClient → KobisParser → [트랜잭션] MovieDao.updateDetail
 → CollectLogDao.insert 한 줄
 → 세션에 결과를 담고 redirect → GET /admin/collect → collect.jsp (결과는 한 번만)
```

**날짜별 박스오피스 (02)**
```
GET /boxoffice?date=2026-05-02
 → BoxOfficeServlet  서비스를 부르기만 함
 → BoxOfficeService.load
     저장된 첫 날·끝 날 읽기 → 볼 날짜 정하기 (형식·범위가 어긋나면 안내 + 볼 수 있는 날짜)
     CollectService.fillDay  있으면 ALREADY / 10분 쉬는 중이면 WAITING / 수집 중이면 BUSY
                             없으면 KOBIS → 저장 → SAVED, 안 되면 FAILED + RetryGuard
     [연결 하나] 그날 10줄 · 전날 10줄 · 1위의 장르·감독
     줄마다 공동 여부 · ReleaseDay(N일차·재개봉) · 역주행, 전날과 비교해 새로 진입·10위 밖
 (날짜를 고르지 않았으면 fillDay 대신 fillRecent — 마지막 날 + 최근 7일의 빈 날)
 → request에 box → boxoffice.jsp → rank-table.jsp · rank-changes.jsp
```

## 13. 확인이 필요한 사항
> A절(4~6절)은 확정 (P035). 아래 13.2의 DQ2·DQ3은 A절 표를 바꾸지 않는 결정이라 남겨 둔 채 확정함.

### 13.1 결정한 것 — DB (D1~D16, 모두 AI 추천대로, P032)
근거와 다른 선택지는 `docs/db-design-review.md` 4절.

| 번호 | 정할 것 | 결정 | 반영 |
|---|---|---|---|
| D1 | 장르·국가·감독 | 자식 표 3개 (+ 순서 칸 `seq`) | 5.2~5.4 |
| D2 | 박스오피스 키 | (날짜, 영화) PK + ~~(날짜, 순위) UNIQUE~~ → 일반 인덱스(002, P109) + (영화, 날짜) 인덱스 | 5.5 |
| D3 | 받은 날짜 판단 | 그 날짜 줄이 있는지 + 동시에 넣다 PK 중복이면 건너뜀 | 5.5 |
| D4 | 평점 | `DECIMAL(2,1)` + CHECK, 서버는 정규식 검사, 평균은 SQL `ROUND(AVG(…), 1)` | 5.7 |
| D5 | 지울 때 | 연결마다 따로 | 4절 표 |
| D6 | 계산값 | 저장 안 하고 열 때 계산 | 4절 |
| D7 | 매출 칸 | 매출액·점유율·누적 매출 (매출액도 BIGINT) | 5.5 |
| D8 | DB 이름·계정 | `boxoffice`, root | 6절 |
| D9 | 찜 키 | (회원, 영화) 복합 PK | 5.8 |
| D10 | 관람 기록 수정 때 영화 | 못 바꿈 | 5.7, BR-12 |
| D11 | 개봉일 출처 | 박스오피스 값, 비면 상세 | 5.1 |
| D12 | 수집 기록 | 연결 없음, 잠금으로 안 씀 | 4절, 5.9 |
| D13 | 제목 | 공백 제거, 상세를 받으면 상세 제목 | 5.1 |
| D14 | 관람 등급 | 심의 목록의 마지막 | 5.1 |
| D15 | CHECK 제약 | 평점·순위·관객 수 등 | 5.0, 각 표 |
| D16 | 칸 크기 | 실측 최대의 2배 이상 | 각 표 |

### 13.2 확인 필요
| 번호 | 질문 | 선택지 | AI 추천과 이유 | 결정 (P번호) |
|---|---|---|---|---|
| DQ1 | **수업 실습 코드에 없던 것**을 써도 되나 — ① 트랜잭션(`setAutoCommit(false)`·`commit`·`rollback`) ② FK·`ON DELETE` ③ 복합 PK ④ CHECK ⑤ `INSERT … ON DUPLICATE KEY UPDATE`(영화 기본 줄 "없으면 넣기") | 쓴다 / 수업 범위만 (① 실패하면 그 날짜 줄을 직접 DELETE ② 연결은 서비스 코드에서만 확인 ③ 번호 id + UNIQUE ④ 서버 검사만 ⑤ SELECT로 확인 뒤 INSERT) | **쓴다** — ①이 없으면 10줄 중 일부만 저장되거나 기록은 실패했는데 찜만 지워질 수 있음(BR-05·13). ②~④는 코드 실수를 DB가 마지막에 막아 줌. ⑤는 자동 보충과 관리자 수집이 같은 새 영화를 동시에 넣을 때 날짜 전체가 실패하는 것을 막음 | **쓴다** (P033–P034). 핵심 정리는 `records/05_code-analysis.md` 5.1 |
| DQ2 | 상영 종료 임박 기준 (BR-08, PRD Q8) | requirements BR-08 후보 ⓐⓑⓒ | 저장된 334일로 재서 정함 — 같은 요일 50%↓ 또는 10위 밖 14일 안 (requirements BR-08) | **결정 (P143–P144)** |
| DQ3 | DTO의 날짜·평점 Java 타입 | `java.sql.Date`(MyDiary와 같음) / `LocalDate` · 평점 `double` | B절(클래스 설계) 때 | 날짜는 **`LocalDate`** (P104, C3). 평점은 05에서 |

## 14. 요구사항 → 설계 추적
| FR | DB 표 | Servlet | Service·DAO | JSP |
|---|---|---|---|---|
| FR-01 기간 수집 | daily_box_offices, movies(+자식 3), collect_logs | CollectServlet | CollectService · KobisClient·KobisParser · MovieDao·BoxOfficeDao·CollectLogDao | `admin/collect.jsp` |
| FR-02 자동 보충 | daily_box_offices, movies, collect_logs | HomeServlet·BoxOfficeServlet | BoxOfficeService → CollectService.fillDay · RetryGuard | `home.jsp`·`boxoffice.jsp` |
| FR-03 영화 상세 수집 | movies, movie_genres·nations·directors | — | CollectService · MovieDao.updateDetail | — |
| FR-04 날짜별 박스오피스 | daily_box_offices + movies | BoxOfficeServlet | BoxOfficeService · ReleaseDay · BoxOfficeDao | `boxoffice.jsp`, `rank-table`·`rank-changes` |
| FR-05 홈 | daily_box_offices, movies, movie_genres·directors, wishes(07) | HomeServlet | BoxOfficeService · BoxOfficeDao · MovieDao | `home.jsp` |
| FR-06 영화 찾기 | movies, movie_genres·nations, daily_box_offices(누적·최고 순위) | MovieListServlet | MovieService · MovieDao.count/search | `movies.jsp` |
| FR-07 영화 상세 | movies(+자식 3), daily_box_offices | MovieDetailServlet | MovieService · MovieDao.findByCode · BoxOfficeDao.findByMovie | `movie-detail.jsp`, `trend.js` |
| FR-08 N일차 비교 | daily_box_offices, movies | CompareServlet | CompareService · ReleaseDay | `compare.jsp`, `compare.js` |
| FR-09 돌파 기록 | daily_box_offices | MovieDetailServlet·CompareServlet·HomeServlet | MilestoneRule · BoxOfficeService.recentMilestones | 상세·비교·홈 |
| FR-10·11 회원 | members | JoinServlet·LoginServlet·LogoutServlet, LoginFilter | MemberService · MemberDao | `member/join.jsp`·`member/login.jsp`, `navbar.jsp` |
| FR-12·18 관람 기록 | watch_records, movies, daily_box_offices, wishes(자동 해제), members(잠금) | WatchListServlet·WatchEditServlet·WatchDeleteServlet | WatchService · WatchRecordDao | `my/watched.jsp`·`watch-edit.jsp`·`watch-delete.jsp` |
| FR-13 찜 | wishes, movies, members(잠금) | WishServlet·MyMovieServlet, MovieDetailServlet | WishService · WishDao | `my/wish.jsp`, `movie-detail.jsp` |
| FR-14 종료 임박 | wishes, daily_box_offices | HomeServlet·WishServlet | WishService · EndingRule · WishDao.findAll | `home.jsp` 카드, `my/wish.jsp` 배지 |
| FR-15 취향 리포트 | watch_records, movie_genres·nations·directors, daily_box_offices | ReportServlet | ReportService · ReportRule · ReportDao · BoxOfficeDao | `my/report.jsp` |
| FR-16 통계 | daily_box_offices, movies, movie_genres | StatsServlet | StatsService · StatsRule · GenreShare · StatsDao · ReportDao.findPublicGenres | `stats.jsp` |
| FR-17 NEW·역주행 | daily_box_offices, movies | HomeServlet·BoxOfficeServlet | BoxOfficeService.isComeback | `rank-table.jsp` |

## 15. 설계 검토 및 변경 기록
| 버전 | 날짜 | 무엇을·왜 | P번호 |
|---|---|---|---|
| 0.21 | 2026-12-02 | 7·10·11·14절 09 통계, GenreShare | P159 |
| 0.20 | 2026-12-02 | 7·10·11·14절 08 취향 리포트 | P149 |
| 0.19 | 2026-12-02 | DQ2 결정, 7·14절 07 상영 종료 임박 | P144 |
| 0.18 | 2026-12-02 | 7절 `MyPage` — 05 전체 점검 X1·X2 | P139 |
| 0.17 | 2026-12-01 | 7·9·10·11·14절 05 관람 기록·보고 싶은 영화 | P137 |
| 0.16 | 2026-12-01 | 7·9절 04 전체 점검 (NoStoreFilter, need 표시, 오류 문구) | P135 |
| 0.15 | 2026-12-01 | 7·9·10·11·14절 04 회원 | P133 |
| 0.14 | 2026-12-01 | 7·10·11·14절 06 흥행 비교·관객 돌파 | P128 |
| 0.13 | 2026-12-01 | 7·10·11·14절 03 영화 찾기·상세. 순위표가 좁아지는 폭을 992 → 768px로 바로잡음(문서가 틀렸음) | P124 |
| 0.12 | 2026-12-01 | 7·8·9·11·12절 — `fillRecent`(S1), 깨진 주소 400(S9), favicon | P121 |
| 0.11 | 2026-11-30 | 7·8·10·11·12·14절 홈·날짜별(02) — BoxOfficeService·ReleaseDay·RetryGuard, `fillDay` 결과 종류, 조각 2개. 0-5의 DB 확인 클래스 3개는 지움 | P115–P116 |
| 0.10 | 2026-11-30 | 3·8·10·11·12·14절을 0~1단계에 만든 것으로 채움, 8절 마지막 날·상세 연속 실패 | P112–P114 |
| 0.9 | 2026-11-30 | 5.5·D2·ERD 공동 순위 허용 (`db/002`) | P108–P110 |
| 0.8 | 2026-11-30 | 7·8절 수집, DQ3 날짜 LocalDate, 9절 오류 화면에 403 | P104–P105 |
| 0.7 | 2026-11-27 | 9절 오류 화면을 실제로 만든 것으로 — 400·405·Throwable 추가, `metadata-complete`, `setStatus`는 error-page를 안 부름, `/%` 한계 (0-6) | P094–P096 |
| 0.6 | 2026-11-26 | 10절에 첫 주소 `/` 한 줄 — 0-5 `HomeServlet`(`@WebServlet("")`) + `home.jsp`, 지금은 DB 연결 상태, 2단계에서 홈으로 | P088–P090 |
| 0.5 | 2026-11-26 | 9절 인코딩 필터 방식·세션 이름 `loginMember`, 11절 공통 조각 표(header·navbar·footer)와 디자인 규칙 파일 — 0-4 구현 결과를 반영. A절 표는 그대로 | P081–P084 |
| 0.4 | 2026-11-26 | 6절 연결 주소에 `connectTimeout=5000` 추가 — MySQL이 응답하지 않을 때 화면이 끝없이 기다리지 않게 (0-3 DBUtil H4, 체크리스트 2.11). 표 정의는 그대로 | P074–P075 |
| 0.3 | 2026-11-23 | **A. 데이터베이스(4~6절) 확정** — 0.2 내용 그대로. 남은 DQ2(상영 종료 기준)는 데이터 수집 뒤, DQ3(DTO 타입)은 B절에서 정함 | P035 |
| 0.2 | 2026-11-23 | A. 데이터베이스 초안 — ERD, 표 9개 정의, 스키마 규칙. KOBIS 실측 점검(`db-design-review.md`)을 거쳐 D1~D16을 AI 추천대로 결정. 수업 밖 개념 5개는 DQ1 — 쓰기로 결정(P034) | P029–P034 |
| 0.1 | 2026-11-23 | 빈 틀 + 1절 기술 구성 | P008 |
