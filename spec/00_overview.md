# 00. 전체 순서

> 상태: 초안 (P042, AI 작성 → 사용자 확정) · 어떤 기능을 어떤 순서로 만들지 정하는 지도. 기능마다 `_template.md`를 복사해 파일을 만든다.
> 기준 문서: requirements v1.1(FR·BR·EX), design.md 0.3(A. DB 확정), PRD 13절 일정

## 만드는 순서
| 순서 | 파일 | 기능 (FR) | DB | DAO·API | Servlet | JSP | 일정 (PRD 13절) | 상태 |
|---|---|---|---|---|---|---|---|---|
| 0 | `00_setup` | 프로젝트 틀: **DB 스키마(001)**, Maven 프로젝트, DBUtil 연결, 인코딩 필터, 공통 레이아웃·출처 푸터(FR-19), **"DB 한 줄 → Servlet → JSP"** | 9개 표 전부 | DBUtil | 연결 확인용 1개 | 공통 header·navbar·footer | 11/26 | **완료** (P096) — 0-1 DB 스키마 (P046)·0-2 Maven 틀 (P071)·0-3 DBUtil (P077)·0-4 필터·공통 레이아웃 (P085)·0-5 DB 한 줄 → JSP (P092)·0-6 전체 점검·오류 화면 (P096). 다음: api-spec B절·design B·C절 → 01 수집 |
| 1 | `01_collect` | FR-01 기간 수집 · FR-02 없는 날짜 자동 보충 · FR-03 영화 상세 수집 | movies(+자식 3), daily_box_offices, collect_logs | KobisClient, 파싱, MovieDao·BoxOfficeDao·CollectLogDao | `/admin/collect` | 수집 화면 | 11/30 | **끝** (전체 점검 P114) — 커밋 `c1f2a0e` |
| 2 | `02_boxoffice` | FR-04 날짜별 박스오피스 · FR-05 홈 · FR-02 화면 · (FR-17 NEW·역주행 배지) | daily_box_offices, movies | BoxOfficeDao·MovieDao, BoxOfficeService | `/`, `/boxoffice` | 홈, 박스오피스 | 12/01 | **끝** (전체 점검 P121) — 커밋 `c1f2a0e` |
| 3 | `03_movies` | FR-06 영화 찾기 · FR-07 영화 상세 + 흥행 추이 | movies(+자식 3), daily_box_offices | MovieDao | `/movies`, `/movies/detail` | 영화 찾기, 상세 | 12/01 | **끝** (전체 점검 P126) — 커밋 `c1f2a0e` |
| 4 | `04_member` | FR-10 회원가입 · FR-11 로그인·로그아웃 | members | MemberDao | `/join`, `/login`, `/logout` | 가입, 로그인 | 12/02 | **끝** (전체 점검 P135) — 커밋 `c1f2a0e` |
| 5 | `05_watch-wish` | FR-12 관람 기록 · FR-13 보고 싶은 영화 · (FR-18 관람 시점) | watch_records, wishes | WatchRecordDao·WishDao | `/my/watched`, `/my/wish` | 관람 기록, 찜 | 12/03 | **끝** (전체 점검 P139) — 커밋 `c1f2a0e` |
| 6 | `06_compare` | ★ FR-08 개봉 N일차 비교 · ★ FR-09 관객 돌파 기록 | daily_box_offices | (계산) | `/compare` | 흥행 비교, 상세·홈의 돌파 | 12/02 | **끝** (전체 점검 P130) — 커밋 `c1f2a0e` |
| 7 | `07_ending-alert` | ★ FR-14 상영 종료 임박 경고 — BR-08 기준(DQ2)을 수집한 데이터로 여기서 정함 | wishes, daily_box_offices | (계산) | (홈·찜 안에서) | 경고 카드·배지 | 12/03 | **끝** (전체 점검 P146) — 커밋 `64c6326` |
| 8 | `08_report` | ★ FR-15 내 취향 리포트 | watch_records, movie_genres·nations·directors, daily_box_offices | (집계) | `/my/report` | 취향 리포트 | 12/04 | **끝** (전체 점검 P152) — 커밋 `be4ba94` |
| 9 | `09_stats` | (선택) FR-16 통계 | daily_box_offices, movie_genres | (집계) | `/stats` | 통계 | 시간 되면 | **끝** (전체 점검 P161) — 커밋 `610ec8b` |

## 순서를 정하는 기준
- **실제 진행 순서 (P103)**: 1 → 2 → 3 → **6** → 4 → 5 → 7 → 8 → 9. 6(비교·돌파)은 로그인 없이 되므로 앞으로 당김. 범위는 미리 줄이지 않고 12/03 저녁에 정한다
- **진행 묶음 (P103)**: 기능 하나에 가이드·계획을 한 번씩. api-spec B절·design B·C절은 그 기능에 필요한 줄만 시작할 때 확정
- 다른 기능이 기대는 것(공통 틀, 수집된 데이터)을 먼저 — 그래서 0 틀 → 1 수집
- 한 기능을 DB → 화면까지 끝낸 뒤 다음으로 (층별로 한꺼번에 만들지 않는다). 단 DB 스키마는 설계를 9개 표 한 묶음으로 확정했으므로 0-1에서 한 번에 만든다 (P042)
- 0단계에서 **끝에서 끝까지 한 줄**이 먼저 통하게 해서 연결 문제(드라이버·한글 깨짐·경로)를 일찍 찾는다
- ★ 차별점(6·7·8)은 수집·상세·회원이 있어야 계산할 수 있어 뒤에 둔다

## 공통으로 먼저 정할 것
- [x] Java·Tomcat 버전: Java release 17, Tomcat 11.0.25 → `jakarta.*` (P007)
- [x] IDE·Maven 실행: Eclipse 4.40 내장 Maven(m2e). 명령줄 `mvn` 없음 (P007)
- [x] JSON 라이브러리: `org.json` + `HttpURLConnection` (수업 방식, P007)
- [x] 설정 파일: `src/main/resources/db.properties`·`api.properties`, Git 제외, `*.properties.example`만 올림 (P008)
- [x] 로그인: 필요 — 관람 기록·찜·취향 리포트가 사람별 (PRD Q5, P018)
- [x] DB: `boxoffice`, root, utf8mb4 (design.md 6절, P035)
- [x] 패키지 이름: `com.boxoffice` (하위 controller·service·dao·dto·api·util·filter는 파일이 생길 때), 프로젝트·주소 `gaekseok` (P068)
- [x] Git 저장소: 로컬만, `main`. 커밋 규칙(한국어·`[back]` 등)은 첫 커밋부터 적용, 사용자가 요청할 때만 커밋 (P068–P069)
