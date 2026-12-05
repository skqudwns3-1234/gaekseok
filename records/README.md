# 보고서 재료

> **보고서 양식이 나왔다 (2026-12-02, P154)** → 원문은 `report-template.md`. 아래 매핑은 그 양식 목차 기준이다. (11-19에 React 양식으로 잡았던 임시 매핑은 이것으로 바꿈)
> **초안: `../report/report-draft.md` (v0.3, P171·P173·P178, 캡처 P189)** — 양식 순서로 채움, 빈 칸은 `[본인 작성]`·`[캡처 F..]`·`[그림]`, 맨 끝 "남은 재료" 표.
> 보고서를 쓸 때 Claude에게 **"보고서 작성하자"** 라고 하면 이 파일들을 읽고 항목별 초안과 빠진 부분을 알려 준다.

## 교수님이 중요하게 보는 것 (사용자 전달, P154)
1. **왜 만드냐 · 어떻게 만드냐 — 배경이 가장 중요하다.** 기능 나열보다 "이 서비스가 왜 필요한지(문제·동기)"와 "어떤 과정·방법으로 만들었는지(설계 → 구현 → 검증)"를 앞세운다
   - **왜** → 1.1 개발 목적 및 배경이 중심. 1.2 기능 표의 ★ 차별점, 3.1 왜 KOBIS인지, 5장 기능마다 "이 기능이 왜 필요한지"까지 이어지게 쓴다
   - **어떻게** → 2장 설계 + 5장 "처리 과정" + 6장 AI 활용. 문서 먼저(PRD → requirements → design·api-spec → 코드 → test-cases), 요청 단위로 하나씩, 층 순서(DB → DAO → API → Service → Servlet → JSP)로 세로로 자르기, 예외를 실제로 일으켜 확인한 과정을 근거로 쓴다
2. **최종 서비스 화면은 보고서만 보고도 동작을 전부 알 수 있을 만큼 꼼꼼하게.** 화면 하나에 캡처 하나가 아니라, 동작(입력 → 결과, 정상·빈 상태·오류)마다 캡처와 설명을 둔다 → 아래 "최종 화면 캡처 목록"

## 보고서 목차 ↔ 재료 파일

| 양식 항목 | 재료 파일 | 상태 (12-02) |
|---|---|---|
| 기본 정보 (프로젝트명, 주제, 기간, 외부 API, 환경, GitHub URL) | `02_dev-log.md` 상단 표, `../PRD.md` §1 | GitHub URL·총 소요 시간 빔 |
| **1.1 개발 목적 및 배경 — 왜 (중점)** | `../PRD.md` §2 문제 정의, `01_planning.md` §1–§2 (주제 고른 과정 P002–P004), `assignment.md` 교수님 안내 (P003) | PRD §2 채움 (P175~P178: 1·2번 관객 글 조사, 3번 본인 경험) → 초안 1.1 ②에 반영 |
| 1.2 서비스 주요 기능 (5개 표) | `../PRD.md` §6 (★ 차별점), `../spec/00_overview.md` | 있음 |
| 1.3 서비스 주요 화면 | `screenshots/final-*` (아래 목록) | 찍음 59장 (12-05, P181–P184), 초안 1.3·5장·7.1에 넣음 (P189) |
| 2.1 개발 환경 | `CLAUDE.md` 기술과 폴더, `02_dev-log.md` 상단, `../docs/design.md` §1 | 있음 |
| 2.2 시스템 구성도 (그림) | `../docs/design.md` §2 MVC, §8 수집 흐름, §12 데이터 흐름 | 그림 따로 만들어야 함 |
| 2.3 프로젝트 구조 (패키지·클래스 역할 + 디렉터리 캡처) | `../docs/design.md` §3·§7, `05_code-analysis.md` §2 | Eclipse 디렉터리 캡처 필요 |
| 3.1 API 조사 (+ 왜 이 API를 골랐는지) | `01_planning.md` §2 ③ API 비교, `../docs/api-spec.md` A0–A2, KOBIS 약관 결정 (P021–P025) | 있음 |
| 3.2 API 요청 코드 · JSON 응답 캡처 | `src/main/java/.../api/`, `../docs/api-spec.md` A3 | `../report/figures/kobis-json-response.png` 넣음 (P190) |
| 3.3 JSON 파싱 코드 · 파싱 결과 캡처 | `../docs/api-spec.md` C1 (JSON → DTO → DB), `05_code-analysis.md` §3 | `kobis-parse-result.png`, `kobis-parser-check.png` 넣음 (P190), §3 본인 말로 빔 |
| 4.1 DB·테이블 설계 + ERD | `../docs/design.md` §4 ERD · §5 표 정의, `../db/*.sql`, `../docs/db-design-review.md` | ERD 이미지로 내보내기 필요 |
| **5. 주요 기능 구현 (3개 이상, 처리 과정 — 어떻게)** | `02_dev-log.md`, `../spec/0*.md`, `01_planning.md` ⑨–㉔ (기능마다 결정), `../docs/api-spec.md` B2 | 있음 — ★ 기능(06 비교·07 종료 임박·08 리포트) 위주 추천 |
| 6.1 사용한 AI 도구 | `02_dev-log.md` 상단 | 있음 |
| 6.2 사례 1 요구사항 분석·설계 | `01_planning.md` §2 ①②④, §4 (빈칸 10개 발견 P031–P032) + `prompt-log.md` | 있음 |
| 6.2 사례 2 코드 생성·API 연동 | `02_dev-log.md` 01 수집, `05_code-analysis.md` §3 + `prompt-log.md` | 있음 |
| 6.2 사례 3 오류 해결·테스트 | `03_errors-and-tests.md` (E08 공동 2위, E11 예약어, E12 교착 등) | 있음 |
| 6.3 AI 생성 코드 이해·검증 (2개) | `05_code-analysis.md` §1–§4, `03_errors-and-tests.md` 검증 표, `../docs/test-cases.md`, `04_improvements.md` | §1 전체 구조 본인 말로 빔 |
| 7.1 최종 구현 결과 + 최종 화면 | `../spec/00_overview.md`, `assignment.md` 요건 체크, `screenshots/final-*` | 요건 체크 표 일부 미체크 |
| 7.2 배운 점 (새 기술, 어려웠던 점, AI 느낀 점) | `07_reflection.md`, `05_code-analysis.md` §5 새로 배운 개념 | ⚠ `07_reflection.md` 비어 있음 |
| 모든 "사용한 프롬프트" 칸 | `prompt-log.md` (P001…) | 훅이 자동 기록 |

- `06_self-assessment.md`(역량 자기평가)는 이 양식에 없다 → 보고서에 쓰지 않음 (P006 보류 결정대로)

## 최종 화면 캡처 목록 (1.3 · 5장 · 7.1에 씀)
> 기준: 보고서만 보고도 동작을 다 알 수 있게. 시연용 계정에 관람 기록 5편 이상·찜 여러 편을 넣은 뒤 찍는다.  데스크톱(1280)이 기본, 모바일(375)은 대표 화면 몇 개만.
> 개발 중에 찍은 `02_*`·`05_*` 등은 그때의 화면이라 홈 경고처럼 나중 기능이 빠져 있다 — 최종본은 다시 찍는다.
> 계정·순서·동작별 캡처 한 장씩은 `final-test-plan.md` 2절 (P164 계획, P165 승인). 파일명 `final-F번호-이름-폭.png`

| 번호 | 화면 · 동작 | 누가 | 보여 줄 것 |
|---|---|---|---|
| F01 | 홈 | 방문자 | 최근 박스오피스 10위, 신규 진입·순위 변동, 돌파 소식, 푸터 출처 표시 / 오전 안내 화면(BR-02) |
| F02 | 홈 (로그인) | 회원 | ★ 상영 종료 임박 경고 카드 |
| F03 | 날짜별 박스오피스 | 방문자 | 날짜 고르기 → 그날 10위, 이전·다음 날, 범위 밖 날짜 안내, 공동 순위 날(06-24) |
| F04 | 영화 찾기 | 방문자 | 제목 검색, 장르·국가·연도 필터, 정렬 3가지(누적·개봉일·최고 순위), 페이지, 결과 없음 |
| F05 | 영화 상세 | 방문자·회원 | 기본 정보, 숫자 4개, 흥행 추이 차트+표, ★ 돌파 기록, 찜·기록 버튼 (방문자는 로그인 안내), 없는 영화 404 |
| F06 | ★ 흥행 비교 | 방문자 | 영화 추가 검색 → 2~3편 개봉 N일차 차트, 지표 3가지(누적·일별·순위), 돌파 기록 비교, 잘못된 코드 안내, 빈 상태(예시 링크) |
| F07 | 회원가입 | 방문자 | 가입 화면, 입력 오류 칸별 안내 (실제 가입은 하지 않음, P165) |
| F08 | 로그인·로그아웃 | 방문자 | 로그인 실패 안내, 회원 화면을 열면 로그인으로 → 로그인 뒤 원래 화면, 로그아웃 뒤 뒤로 가기 |
| F09 | 관람 기록 쓰기 | 회원 | 영화 고르기 → 관람일·평점·한줄평 → 입력 오류, 같은 날 중복 안내, 저장 뒤 목록 안내 (넣은 1건은 F10에서 지움) |
| F10 | 관람 기록 목록·고치기·지우기 | 회원 | 목록(페이지), 고치기, 지우기 확인 화면 → 지운 뒤 같은 쪽, 남의 기록 404 |
| F11 | 보고 싶은 영화 | 회원 | 상세에서 담기·빼기, 목록, 빼고 [다시 담기] 안내 (찜 6편으로 되돌림) |
| F12 | ★ 종료 임박 (찜 목록) | 회원 | 영화마다 경고 단계·이유 배지, 경고 먼저 정렬, 기준 날짜 |
| F13 | ★ 내 취향 리포트 | 회원 | 기록 5편 미만 빈 상태, 장르·국가·감독 분포, 대중 흥행 장르와 비교 |
| F14 | 박스오피스 수집 | 관리자 | 저장 현황, 이미 저장된 기간 수집 → 건너뜀 결과, 31일 넘김 입력 오류, 최근 기록, 일반 회원은 403 |
| F15 | 오류 화면 | 모두 | 404, 깨진 주소 400 |
| F16 | 모바일 | 모두 | 홈·상세·비교 375 화면 (메뉴 펼침 포함) |
| F17 | 통계 (09, P164에서 추가) | 모두 | 월별 관객 막대(고른 달 칠함, 덜 찬 달 "12.01까지 · 1일치"), 장르 점유율, 롱런 TOP 10("1.1 전부터"·재개봉 표시), 기간 고르기, 잘못된 `?month=` 안내 |

### 찍은 파일 (12-05 02:17~03:05, P181–P184)
- F01: `final-F01-home-morning-1280.png`, `final-F01-morning-yesterday-1280.png`
- F02: `final-F02-home-member-1280.png`
- F03: `final-F03-boxoffice-date-1280.png`, `final-F03-boxoffice-outofrange-1280.png`, `final-F03-boxoffice-prev-1280.png`, `final-F03-boxoffice-tie-1280.png`
- F04: `final-F04-movies-empty-1280.png`, `final-F04-movies-filter-1280.png`, `final-F04-movies-page2-1280.png`, `final-F04-movies-search-1280.png`, `final-F04-movies-sort-acc-1280.png`, `final-F04-movies-sort-open-1280.png`, `final-F04-movies-sort-rank-1280.png`
- F05: `final-F05-detail-404-1280.png`, `final-F05-detail-guest-1280.png`, `final-F05-detail-guest-wish-1280.png`, `final-F05-detail-member-1280.png`, `final-F05-detail-table-1280.png`
- F06: `final-F06-compare-acc-1280.png`, `final-F06-compare-add-1280.png`, `final-F06-compare-badcode-1280.png`, `final-F06-compare-cnt-1280.png`, `final-F06-compare-empty-1280.png`, `final-F06-compare-rank-1280.png`
- F07: `final-F07-join-1280.png`, `final-F07-join-errors-1280.png`
- F08: `final-F08-login-fail-1280.png`, `final-F08-login-return-1280.png`, `final-F08-logout-back-1280.png`, `final-F08-need-login-1280.png`
- F09: `final-F09-watch-duplicate-1280.png`, `final-F09-watch-errors-1280.png`, `final-F09-watch-form-1280.png`, `final-F09-watch-pick-1280.png`, `final-F09-watch-saved-1280.png`
- F10: `final-F10-watched-delete-confirm-1280.png`, `final-F10-watched-deleted-1280.png`, `final-F10-watched-edit-1280.png`, `final-F10-watched-others-404-1280.png`, `final-F10-watched-page1-1280.png`
- F11: `final-F11-wish-added-1280.png`, `final-F11-wish-list-1280.png`, `final-F11-wish-removed-1280.png`
- F12: `final-F12-wish-ending-1280.png`
- F13: `final-F13-report-1280.png`, `final-F13-report-empty-1280.png`
- F14: `final-F14-collect-31days-1280.png`, `final-F14-collect-403-1280.png`, `final-F14-collect-skipped-1280.png`, `final-F14-collect-status-1280.png`
- F15: `final-F15-error-400-1280.png`, `final-F15-error-404-1280.png`
- F16: `final-F16-mobile-compare-375.png`, `final-F16-mobile-detail-375.png`, `final-F16-mobile-home-375.png`, `final-F16-mobile-menu-375.png`
- F17: `final-F17-stats-all-1280.png`, `final-F17-stats-aug-1280.png`, `final-F17-stats-badmonth-1280.png`
- 계획과 다른 점: F01 오후 대신 오전 화면(+어제를 고른 안내), F10 2쪽 없음(20건/쪽), F13 빈 상태와 F08③은 같은 화면(관리자 로그인 직후 `/my/report`)

## 나중에 되돌릴 수 없는 것 — 미리 챙기기
- [ ] `06_self-assessment.md`의 **시작 전** 점수 채우기 — **보류 (P006)** → 양식에 자기평가가 없어 쓰지 않음 (P154)
- [ ] `01_planning.md` §1 초기 아이디어를 **AI와 상의하기 전에** 직접 쓰기 (2.3 "처음 요구사항에서 부족했던 부분"의 비교 대상)
- [ ] UI를 고치기 전에는 항상 **개선 전 화면 캡처**
- [ ] 오류 메시지는 요약하지 말고 **원문 그대로** 붙여넣기 (Tomcat 콘솔·스택 트레이스 포함)

## 규칙
- 번호: 프롬프트 `P001`, 오류 `E01`, 개선 `I01`
- 캡처 파일명: `screenshots/I01-before.png`, `screenshots/E02-error.png`, `screenshots/final-F01-home.png`
- Claude Code 밖의 AI 도구(ChatGPT, Gemini 등)를 썼다면 그 프롬프트와 답을 Claude에게 붙여넣고 "기록해줘"라고 하면 로그에 남긴다
- 프롬프트는 이 폴더(`Desktop\BackEnd Project`)를 작업 폴더로 연 세션에서만 자동 기록된다
