# 00. 프로젝트 틀 — DB 스키마 · Maven · 연결 · 공통 레이아웃

> 상태: 초안 (P042, AI 작성 → 사용자 확정) · 관련: FR-19, NFR(인코딩·비밀 값), design.md 1~3·5~6절, 표 9개 전부
> 0단계는 기능 하나가 아니라 **모든 기능이 기대는 틀**이다. 끝나면 "DB 한 줄 → Servlet → JSP"가 브라우저에 보인다.

## 이 단계의 목적
DB 표 9개가 만들어지고, Maven 웹 프로젝트가 Tomcat 11에서 돌며, DBUtil로 MySQL에 연결해 한 줄을 JSP에 보여 준다. 한글이 요청·응답·DB 어디서도 깨지지 않는다.

## A. 데이터 (DB)
| 표 | 바뀌는 것 | 스크립트 |
|---|---|---|
| movies, movie_genres, movie_nations, movie_directors, daily_box_offices, members, watch_records, wishes, collect_logs | 새로 만듦 (design.md 5절 그대로) | `db/001_init.sql` |
| — | 확인 (구조 + 예외 일으키기, ROLLBACK) | `db/test/001_check.sql` |

## B. 외부 API
- 없음 (1단계 `01_collect`에서)

## C. 서버
| 층 | 클래스·메서드 | 하는 일 |
|---|---|---|
| util | `DBUtil.getConnection()` | `db.properties`를 읽어 `DriverManager`로 연결 (0-3) |
| filter | 인코딩 필터 | 요청·응답 UTF-8 (0-4) |
| Servlet | 연결 확인용 1개 | DB에서 한 줄 읽어 `request`에 담고 forward (0-5) |

## D. 화면 (JSP)
- 공통: `WEB-INF/views/common/header.jsp`·`navbar.jsp`·`footer.jsp`(출처 문구 FR-19), Bootstrap 5.3.3 CDN (0-4)
- 확인용 JSP 1개 (0-5)

## 예외 (체크리스트에서 미리 고른 것)
| 경우 | 화면·결과 | 처리 | EX |
|---|---|---|---|
| DB가 이미 있음 | 001이 첫 줄에서 멈춤 | IF NOT EXISTS·DROP 없음, 지울지는 사용자 결정 | (0-1) |
| 한글 깨짐 (스크립트·요청·응답·DB) | 글자가 ?·깨진 글자 | 파일 UTF-8, `--default-character-set=utf8mb4`, 인코딩 필터, 연결 주소 `characterEncoding=UTF-8` | NFR |
| 표가 일부만 만들어짐 | 001이 중간에 멈춤 | DDL은 되돌릴 수 없음 → 남은 표를 보여 주고 사용자 확인 뒤 처리. **일으키지 않음 (0-6 R5, P094)**: 001은 이미 한 번에 성공(DT-01)했고, 다시 일으키려면 `boxoffice`를 지워야 함(데이터 삭제). 처리 방법은 001 머리말 주석에 적어 둠 | (0-1) |
| CHECK·FK·키가 실제로 동작하지 않음 | 잘못된 데이터 저장 | `001_check.sql`로 일부러 일으켜 확인 | (0-1) |
| DB 연결 실패 (비밀번호·포트·드라이버) | 500 대신 안내 | DBUtil에서 원인 로그, 비밀번호는 로그에 남기지 않음 | (0-3) |
| 날짜가 하루 밀림 | DATE 값이 다름 | 연결 주소 `connectionTimeZone=Asia/Seoul` | (0-3) |
| 비밀 값이 Git에 올라감 | — | `.gitignore`에 `*.properties`, `*.properties.example`만 | NFR-04 (0-2) |

## 완료 기준
- [x] 표 9개가 design.md 5절과 같다 (`001_check.sql` B절, P046)
- [x] 예외 표의 경우를 실제로 일으켜 확인 (0-1~0-5, "표 일부만"은 이유를 적고 제외 — 0-6 R5)
- [x] 브라우저에서 "DB 한 줄 → JSP"가 한글로 보인다 (0-5, P090)
- [x] 사용자가 직접 써 봄 (0-4 P085, 0-5 P092)

## 확인이 필요한 사항 (사용자 결정)
| 번호 | 질문 | 선택지 | AI 추천과 이유 | 결정 (P번호) |
|---|---|---|---|---|
| S0-1 | 패키지 이름 | `com.boxoffice` / `com.gaekseok` | `com.boxoffice` — DB 이름·문서 예시와 같음 | **`com.boxoffice`**, 프로젝트(artifactId·주소) `gaekseok` (P068) |
| S0-2 | Git 저장소 | 로컬만 / 로컬 + GitHub 비공개 / 안 만듦 | 로컬만 — 기록·되돌리기, 약관상 공개 안 함 | **로컬만**, 브랜치 `main`, 첫 커밋 전 비밀 값 확인 (P068–P069) |

## 요청 단위 목록 (순서대로 직접 요청)
| 단위 | 층 | 무엇을 | 끝나면 확인할 것 | 요청 P번호 |
|---|---|---|---|---|
| 0-1 ✅ | DB | `db/001_init.sql` 표 9개 + `db/test/001_check.sql` 확인 스크립트 | 001 실행·두 번 실행 시 멈춤·확인 스크립트 결과가 기대와 같음 → **완료** (DT-01~17, `db/test/001_check_result.txt`) | P042–P046 |
| 0-2 ✅ | Maven 틀 | `pom.xml`(jakarta servlet·jsp·jstl, mysql-connector-j 9.3.0, org.json 20250517, jBCrypt), 폴더, `.gitignore`, `db.properties.example`, 임시 `index.jsp`, `git init` | Eclipse에서 Tomcat 11로 실행 → **완료** (`/gaekseok/` 한글·Tomcat/11.0.25, X7 한글 깨짐 일으켜 확인, X8 비밀 값 확인, E03 Eclipse 새로고침 설정) | P068–P071 |
| 0-3 ✅ | util | `DBUtil` + `db.properties` + 확인 클래스 `DBUtilCheck`(남김) | 연결해 `SELECT 1`·한글 한 줄 → **완료** (UT-01~10 통과, Y4 5초 제한 실측 5,227ms, 사용자 Eclipse 실행 "모두 통과" P077) | P073–P077 |
| 0-4 ✅ | filter·JSP | 인코딩 필터 + 공통 header·navbar·footer(출처) + `gaekseok.css` | 한글 폼 전송이 안 깨짐 → **완료** (서버 UTF-8 설정을 막고 필터 있음/없음 비교: 있음 정상, 없음 POST 깨짐. Z3~Z10 확인, 캡처 `records/screenshots/0-4_*`) | P079–P084 |
| 0-5 ✅ | Servlet·JSP | "DB 한 줄 → Servlet → JSP" — `DbStatus`·`TableInfo`(DTO), `DbStatusDao`, `HomeServlet`(`@WebServlet("")`), `WEB-INF/views/home.jsp`, 임시 index.jsp 지움 | 브라우저에서 보임 → **완료** (DB 이름·버전·시각·표 9개 한글 설명, W1 `"/"` 가로채기·W2 포트 3307 → 안내 + 500·W6 연결 수 그대로 확인, 캡처 `records/screenshots/0-5_*`) | P087–P090 |
| 0-6 ✅ | 전체 점검 | 체크리스트로 0단계 코드 전체 훑기 → 발견 R1~R5 처리: `web.xml` error-page + `error.jsp`, 바닥 링크 44px, `README.md`, favicon은 체크리스트 4절로, "표 일부만"은 이유를 적고 제외 | 예외 표 전부 → **완료** (ET-01~09, `/%` 400은 Tomcat 기본 화면이 남는 한계, 캡처 `records/screenshots/0-6_*`) | P093–P096 |

> 요청 단위마다 AI가 가이드(내부 로직 설명 + 정할 것과 추천 + 생길 수 있는 예외 + 넣을 항목 + 예시 프롬프트)를 먼저 준다.

## 결정 결과·변경 기록
| 날짜 | 무엇을·왜 | P번호 |
|---|---|---|
| 2026-11-24 | 초안 작성. 0-1 요청: 표 9개 전부, 그냥 CREATE, 제약 이름 직접, `--` 주석 + 표 COMMENT, 확인 스크립트 따로(ROLLBACK), 실행은 AI가 터미널을 띄우고 사용자가 비밀번호 입력 | P042 |
| 2026-11-24 | 계획 승인 + "예외 확인 더 잘 해서" → 확인 항목을 20개에서 60여 개로 늘림 (두 번 실행, 대소문자·끝 공백, 평점 경계 5.05, 부모 코드 바꾸기, LIKE 특수문자, ON UPDATE 시각 등) | P043 |
| 2026-11-24 | 0-1 완료: 001 실행(표 9개)·두 번 실행 시 1007로 멈춤·확인 스크립트 기대와 모두 일치. 서버가 막아야 할 것 5가지는 `exception-checklist.md` 4절로 | P044–P046 |
| 2026-11-26 | 0-2 요청: S0-1 `com.boxoffice`·프로젝트 `gaekseok`, S0-2 로컬 Git, MyDiary 버전 + org.json, web.xml 없음, 임시 index.jsp. 계획(예외 X1~X10) 승인 → 적용. 비밀 값 확인: 제외 규칙 4개 동작, 올라갈 파일 37개에 키 파일·키 값·비밀번호 줄 없음 | P068–P069 |
| 2026-11-26 | 0-2 완료: 사용자 Import·실행 확인, X7(인코딩 선언 지우기 → 깨짐 → 되돌림) 확인, E03(Eclipse가 바깥 변경을 모름 → 자동 새로고침 설정). 0-4 참고: Tomcat 11 `conf/web.xml`이 요청·응답을 이미 UTF-8로 둠 | P070–P071 |
| 2026-11-26 | 0-3 요청: 처음 한 번 읽기·SQLException + 원인 머리말·UTF-8 + trim·connectTimeout 5초·확인 클래스·비밀번호는 사용자. 승인 때 Y4는 응답 없는 주소로, DBUtilCheck 남김. 적용 중 BOM 떼기 추가(Y13). design.md 0.4, test-cases 0.3(UT-01~10) | P074–P076 |
| 2026-11-26 | 0-4 요청: 인코딩 필터, `jsp:include`+`jsp:param` 조각 3개, `gaekseok.css` + Pretendard, 메뉴 주소 임시, 로그인 두 갈래 `loginMember`, 출처 문구 + KOBIS 링크 + 과제 안내. 승인 때 출처 띄어쓰기는 계획대로("영화관입장권 통합전산망 오픈API"). 확인 a~d 통과, 필터를 다시 켠 변경은 자동 다시 올림이 안 됨(재시작 필요). design.md 0.5 | P081–P084 |
| 2026-11-26 | 0-5 요청: K1~K6 모두 추천안 — DB 상태 읽기, DTO·DAO·Servlet(Service 생략), `/` 홈 자리 + index.jsp 지움, 실패 시 같은 화면 안내 + 500, `log()`, 포트 3307로 실패 일으키기. 적용 중 바뀐 것: 끝줄 forward 뒤 `return`은 빼고 주석으로 규칙만, `serialVersionUID` 추가. 새 Servlet도 재시작해야 등록됨(E04와 같은 이유) | P088–P090 |
| 2026-11-27 | 0-6 점검(P093) → R1~R5 모두 추천안(P094) → 승인(P095) → 적용·확인(P096). 계획과 달라진 것: 필터 ERROR 디스패치는 404·405·500 한글이 정상이라 안 바꿈(V3, 400은 미확인), 새 버튼 hover를 `@media (hover: hover)` 안에 | P093–P096 |
