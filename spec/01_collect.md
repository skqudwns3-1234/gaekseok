# 01. 박스오피스 수집 (`/admin/collect`)

> 상태: **적용·확인 끝, 사용자 수집·써 보기 대기** (P105) · 관련: FR-01·02·03, movies(+자식 3)·daily_box_offices·collect_logs
> 진행 묶음: 이 파일 하나를 한 묶음으로 (P103). 코드는 층 순서대로.

## 이 단계의 목적
관리자가 기간을 정하면 KOBIS 일별 박스오피스와 새 영화의 상세가 DB에 저장되고 수집 기록이 남는다. 다른 모든 기능의 재료.

## A. 데이터 (DB)
`db/002_allow_tied_rank.sql` — `daily_box_offices` (날짜, 순위) UNIQUE를 일반 인덱스로 (E08). 쓰는 표: movies, movie_genres·nations·directors, daily_box_offices, collect_logs

## B. 외부 API
- api-spec A1(일별 박스오피스)·A2(영화 상세). 주소는 `https`(C6), 연결 5초·읽기 10초, 호출 사이 0.2초(C5)
- 하루 3,000회(P104). 첫 수집 2026-06-01~11-29는 182일 → 박스오피스 182회 + 상세 최대 1,820회 = **많아야 2,002회** (모든 줄이 다른 영화일 때, 실패로 다시 부르는 것은 별도). 2025-01-01부터는 698일이라 최대 7,678회 → 하루에 다 못 받을 수 있음

## C. 서버
| 층 | 클래스 | 하는 일 |
|---|---|---|
| util | `ApiConfig` | `api.properties`에서 키를 한 번 읽음 (DBUtil과 같은 방식) |
| api | `KobisClient` | 주소 만들기 → 호출 → `faultInfo` 확인. 실패는 `KobisException`(종류 + errorCode)으로만. **원래 예외 메시지·원인 예외를 넘기지 않음** (404 때 키가 든 주소가 들어감, P104 실측) |
| api | `KobisParser` | JSON → DTO. 공백 제거·날짜 두 형식·숫자·8자리 코드 검사를 한곳에서 |
| dto | `Movie`, `DailyBoxOffice`, `CollectLog`, `CollectResult` | 날짜는 `LocalDate`(C3) |
| dao | `MovieDao`, `BoxOfficeDao`, `CollectLogDao` | `Connection`을 받아 씀 — 트랜잭션 경계는 서비스가 정함 |
| service | `CollectService` | 하루 저장 트랜잭션, 상세 트랜잭션, 건너뜀, 연속 실패 3일이면 멈춤(C4), 동시에 하나만(BR-17), 자동 보충 메서드(C8) |
| controller | `CollectServlet` | GET 화면 / POST 검사 → 수집 → redirect. 4번 전까지 내 PC 접속만(C1) |

## D. 화면
`WEB-INF/views/admin/collect.jsp` — 샘플 A (사용자 승인 P105). 캡처 `records/screenshots/01_collect-*.jpg`

## 예외
X1~X18은 모두 일으켜 확인 → test-cases 3.0.5 CT-01~19. **X5(호출 제한 초과)의 실제 응답만 미확인**

## 완료 기준
- [x] AC-01-1(06-01~07로)·2·3, AC-02-1(서비스까지), AC-03-1·2
- [ ] AC-02-2 화면은 02에서
- [x] 예외 표의 경우를 실제로 일으켜 확인 (X5 제외)
- [x] 2026-06-01~11-29 수집 (사용자 실행, 182일 — 06-24만 002 뒤 AI가 다시)
- [ ] 사용자가 직접 써 봄

## 결정 결과·변경 기록
| 날짜 | 무엇을·왜 | P번호 |
|---|---|---|
| 2026-11-30 | 초안. C1 내 PC만, C2 한 번에 31일(BR-03의 366을 고침), C3 LocalDate, C4 3일 연속 실패면 멈춤, C5 0.2초, C6 https, C7 저장한 샘플 + 확인용 main, C8 서비스까지 | P104 |
| 2026-11-30 | 적용·확인. 계획에 없던 것: ① `CollectStatus` DTO(현황 숫자) ② `web.xml`·error.jsp에 403(안 넣으면 Tomcat 기본 화면 + 버전) ③ CSS 주소에 `?v=`(브라우저가 옛 CSS를 써서) ④ 표 머리글 `nowrap`(0-6의 `overflow-wrap: anywhere` 때문에 세로로 끊김) ⑤ 샘플 응답을 Git에서 제외(api-spec "응답 원본은 저장소에 두지 않는다"). 오류 화면 버튼 검정 | P105 |
| 2026-11-30 | 사용자 수집 → E08 공동 순위(002 실행 P110, 06-24 저장, 다시 실행하면 1091로 멈춤 P111), I02 요청 중 안내(사용자 제안) | P108–P111 |
| 2026-11-30 | 전체 점검(P112) → R1 낮 12시 기준·R2 하한·R3 상세 개봉일·R4 겹친 이름·R5 상세 연속 실패 문구·R6 문서 빈칸 (P114). R7(다음 기간 미리 채우기)은 나중 | P112–P114 |
