# 코드 구조 분석 · 메모 (보고서 PART 4)

> 과제 목적에 "생성된 코드의 구조와 동작 원리를 이해하고 검증"이 들어 있다. 새 클래스·JSP·테이블을 만들 때마다 들은 설명을 여기에 짧게 남기고, 본인 말로 다시 적어 본다.

## 1. 전체 구조 (구현 뒤 본인 말로)
<!-- 요청 한 번이 브라우저 → Servlet → Service → DAO → MySQL → JSP로 어떻게 흐르는지 -->

## 2. 클래스·파일별 역할
| 층 | 파일 | 역할 | 이렇게 나눈 이유 | P번호 |
|---|---|---|---|---|
| DB | `db/001_init.sql` | DB `boxoffice`와 표 9개를 부모 → 자식 순서로 만듦 (movies → 장르·국가·감독 → 일별 박스오피스 → 회원 → 관람 기록·찜 → 수집 기록) | FK는 가리킬 부모 표가 먼저 있어야 만들어져서 순서가 정해져 있음. DROP·IF NOT EXISTS 없이 이미 있으면 멈추게 해 실수로 지우거나 옛 표를 쓰는 일을 막음 | P042–P044 |
| DB 테스트 | `db/test/001_check.sql` | 구조(information_schema)를 조회하고 잘못된 값을 일부러 넣어 FK·CHECK·키가 실제로 막는지 확인, 끝에 ROLLBACK | 예외를 "실제로 일으켜" 확인하되 데이터가 남지 않게. 같은 확인을 언제든 다시 돌릴 수 있음 | P043–P046 |
| DB 테스트 | `db/test/run_001_check.cmd` | 위 스크립트를 `--force`로 끝까지 실행하고 결과를 `001_check_result.txt`에 저장 | `-e "source"`로는 `--force`가 안 먹어서 첫 오류에서 멈췄음(E01) → 파일을 표준 입력으로 넣으려고 `.cmd`로 | P046 |
| 빌드 | `pom.xml` | 라이브러리 목록과 빌드 방법. m2e가 읽어 라이브러리를 받고 `war`를 보고 웹 프로젝트로 설정 | Servlet·JSP API는 Tomcat에 있어 `provided`(컴파일 때만), JSTL·MySQL 드라이버·org.json·jBCrypt는 Tomcat에 없어 `WEB-INF/lib`에 함께 배포 | P068–P069 |
| 확인용 | `src/main/webapp/index.jsp` (임시) | `<c:out>`으로 한글·Tomcat 버전·주소 앞부분 표시. 0-4부터는 공통 조각을 끼운 레이아웃 미리보기 + 한글 POST·GET 폼(받은 글자·요청 인코딩 표시) | 한 줄로 Tomcat 11·JSTL·한글 응답을 함께 확인. 0-4에서는 필터 있음/없음을 같은 화면으로 비교하려고 폼을 둠. 0-5에서 Servlet → `WEB-INF/views`로 바꾼다 | P068–P070, P082 |
| util | `com.boxoffice.util.DBUtil` | `db.properties`를 처음 한 번 읽어 기억하고, `getConnection()`이 부를 때마다 `DriverManager`로 새 연결을 줌. 실패는 `SQLException` + 머리말 `[DB 설정 파일 없음]`·`[DB 설정 값 없음]`·`[DB 드라이버 없음]`·`[DB 로그인 실패]`(1045)·`[DB 없음]`(1049)·`[DB 연결 불가]`(SQLState 08)·`[DB 오류]` | DAO는 연결 정보가 어디서 오는지 몰라도 되고 닫기만 책임짐. 수업 DreamTour처럼 `null`을 돌려주면 DAO에서 NPE로 원인이 가려져서 예외로 던짐. **static 블록에서 예외를 던지지 않고 원인 문장만 기억** — 던지면 첫 번째는 `ExceptionInInitializerError`, 그다음부터는 원인 없는 `NoClassDefFoundError`가 나서 왜 실패했는지 알 수 없음 | P074–P076 |
| 확인용 | `src/test/java/.../DBUtilCheck` | `main`으로 연결·한글·표 9개·날짜·문자셋을 읽기만 해서 확인 | 0-5 Servlet 전에 util 층만 따로 검증. `src/test`라서 war에 안 들어감. `001_check.sql`처럼 남겨 두고 언제든 다시 돌림 | P075–P076 |
| filter | `com.boxoffice.filter.EncodingFilter` | `@WebFilter("/*")`로 모든 요청이 Servlet·JSP에 닿기 전에 지나감. `request`·`response`에 UTF-8을 정하고 `chain.doFilter`로 넘김. 응답 형식(contentType)은 건드리지 않음 | 수업 코드처럼 서블릿마다 `setCharacterEncoding`을 적으면 하나만 빠뜨려도 그 폼이 깨짐. 서버(Tomcat) 설정에 기대지도 않음 — 서버 설정을 막고 필터만으로 POST 한글이 지켜지는 것을 확인(LT-02·03). contentType까지 바꾸면 CSS·JS도 HTML로 나가 깨지므로 빼 둠 | P081–P084 |
| 화면 조각 | `WEB-INF/views/common/header.jsp`·`navbar.jsp`·`footer.jsp` | header가 `<html>`·`<head>`·`<body>`를 열고, navbar가 두 줄 머리(로고·검색·내 메뉴 / 주 메뉴), footer가 출처와 Bootstrap JS를 두고 `</body></html>`로 닫음. 각 화면은 `<jsp:include>` + `<jsp:param>`(title·menu)으로 끼움 | 모든 화면에 같은 머리·바닥(출처 FR-19)을 한 곳에서 고치기 위해. `WEB-INF` 아래라 주소로 조각만 열 수 없음. 수업 MyDiary는 `footer.jsp`가 `<!DOCTYPE><html>`을 또 열어 완성 HTML에 html이 겹쳤음 → 여기서는 여는 것은 header, 닫는 것은 footer만 하도록 나눔(Z10 확인: 각 1개) | P081–P082 |
| 화면 스타일 | `src/main/webapp/assets/css/gaekseok.css` | Bootstrap CSS 변수(글꼴 Pretendard·글자색·링크 보라·선 색·모서리 0)를 덮어쓰고 시안의 높이·선·바탕 수치만 더함 | Bootstrap은 그대로 뼈대로 쓰고(P080) 시안 색·모양만 한 파일에서 바꾸기 위해. 화면마다 `style=""`을 흩뿌리지 않음 | P081–P082 |
| DTO | `com.boxoffice.dto.TableInfo`·`DbStatus` | `TableInfo`는 표 한 줄(이름·한글 설명), `DbStatus`는 DB 이름·버전·시각(문자열)·표 목록과 `getTableCount()` | DAO가 `ResultSet`을 화면까지 들고 가지 않고 값만 옮기기 위해. JSP가 getter 이름으로 읽음(`${status.tableCount}`). 시각을 SQL `DATE_FORMAT`으로 문자열로 받아 EL에 `T`가 붙지 않게 (수업은 `model` 패키지, 여기는 design 3절대로 `dto`) | P088–P090 |
| DAO | `com.boxoffice.dao.DbStatusDao` | `getStatus()`: 연결 하나로 SQL 두 개(상태 1줄, `information_schema` 표 목록)를 실행해 DTO에 담음. 실패는 `SQLException` 그대로 던짐 | 화면에 무엇을 보여 줄지는 Servlet이 정하게 하려고 DAO는 잡지 않음. 연결·문장·결과를 try-with-resources로 닫음 → 요청 20번 뒤에도 MySQL 연결 수 그대로(HT-04). 필드가 없어 여러 요청이 같이 써도 안전 | P088–P090 |
| Servlet | `com.boxoffice.controller.HomeServlet` | `@WebServlet("")` 첫 주소. DAO 결과를 `status`로 담고, 실패하면 `log()` + 상태 500 + `dbError` → 어느 쪽이든 `home.jsp`로 forward | 수업 Servlet처럼 `ServletException`으로 던지면 Tomcat 기본 500 화면에 스택 트레이스가 보여서 같은 화면 안내로. forward가 마지막 줄이라 `return`은 두지 않고 규칙만 주석으로. `serialVersionUID`는 Eclipse 노란 경고(HttpServlet이 Serializable) 때문 | P088–P090 |
| 화면 | `WEB-INF/views/home.jsp` | 공통 조각을 끼우고 `c:choose`로 실패 / 표 0개 / 정상 세 갈래, 표 목록은 `c:forEach` | Servlet이 담은 값만 출력(스크립틀릿 없음), 모든 값은 `<c:out>`. 2단계 홈에서 박스오피스로 바뀜. 0-4 임시 `index.jsp`는 지움(커밋 `d68d51e`에 남음) | P088–P090 |
| 설정 | `src/main/webapp/WEB-INF/web.xml` | 오류 상태(400·404·405·500)와 잡지 않은 예외(`Throwable`)를 `error.jsp`로 보냄. Servlet·Filter 등록은 하지 않음 | 주석(`@WebServlet`)으로는 "오류 때 보여 줄 화면"을 적을 수 없어서 이것만 둠(0-2 G6에서 "필요해지면 추가"로 미뤘던 것). `metadata-complete="false"`를 빼먹으면(true) 주석 등록이 모두 무시되므로 이유를 주석에 적음 | P094–P096 |
| 화면 | `WEB-INF/views/error.jsp` | Tomcat이 request에 담아 주는 `jakarta.servlet.error.status_code`만 EL로 읽어 "오류 N" + 404 / 그 밖 두 갈래 문구 + [홈으로] | Servlet 없이 JSP 하나로 끝나서 오류 처리 중 또 오류가 날 곳이 적음. 예외 이름·메시지는 일부러 안 꺼냄(원인은 서버 로그) | P094–P096 |
| 설정 | `src/main/resources/db.properties.example` | DB 주소(3306·boxoffice·UTF-8·Asia/Seoul)·사용자 예시, 비밀번호 칸은 비움 | 진짜 파일(`db.properties`)은 Git에서 빼고 예시만 올려, 다른 PC에서도 복사해 값만 채우면 되게 | P068–P069 |

## 3. 외부 API → JSON 파싱 → DB 저장 흐름
<!-- 요청 주소 만들기 → 응답 받기 → JSON에서 필요한 값 꺼내기 → DTO → INSERT, 중복은 어떻게 막았나 -->

## 4. AI 코드에서 이상하거나 불필요했던 부분
| 날짜 | 파일 | 발견한 점 | 조치 | P번호 |
|---|---|---|---|---|
| 2026-11-24 | 디자인 캔버스 2차 `Home2`·`MovieDetail2` (1차도 같은 경향) | 사용자가 "AI 티가 난다(박스 구성·색)"고 지적 → AI가 코드로 확인: ① 색이 Tailwind 기본 팔레트 값 그대로(`#4F46E5`·`#4338CA` indigo, `#1D4ED8` blue, `#9A3412` orange) — 레퍼런스의 보라를 뽑지 않고 익숙한 기본값으로 대신함 ② 모든 구역이 "흰 바탕 + 1px 연한 테두리 + 둥근 모서리 + 같은 안쪽 여백" 카드, 경고 카드 안에 또 카드(카드 속 카드) ③ 같은 크기 카드 3장 한 줄, 큰 숫자 줄(KPI), 설명 + 버튼만 있는 홍보 카드("개봉 N일차로 겨뤄 보기") ④ 모든 버튼·제목 앞에 같은 선 아이콘 ⑤ 제목마다 회색 설명 한 줄("~해요"), 배지 제목과 본문이 같은 말 반복 ⑥ 상태마다 "연한 바탕 + 연한 테두리 + 진한 글자" 배지 쌍. Bootstrap 때문은 아님 — Bootstrap도 테두리 없는 표, `list-group-flush`, 굵은 구분선 섹션 제목, `$primary` 색 변경이 가능 | 고칠 방향을 사용자에게 제시하고 고르게 함 (적용 전) | P048 |
| 2026-11-24 | 디자인 캔버스 3차 `Home3` | 사용자가 "주황색이 '나 클로드에요' 같다"고 지적 → AI 확인: 경고색 `#B23A12`(녹슨 주황)와 글자색 `#141414`가 Claude(Anthropic) 브랜드의 클레이 주황 `#D97757`·슬레이트 `#141413`과 같은 계열 — AI가 익숙한 조합을 또 고름. 폰트: Noto Sans KR은 읽기 무난하지만 AI 시안 기본값, Oswald(숫자)는 한글 단위와 높이·모양이 어긋나고 템플릿 느낌 | 경고색·폰트 선택지를 사용자에게 제시 (적용 전) | P050 |
| 2026-11-24 | 디자인 캔버스 3차 `Home3`·`HomeMobile3` 돌파 소식 | AI가 흥행 비교 3차 숫자를 홈 TOP 10 표와 맞추다 스스로 발견: ① 퇴근길 히어로 "450만 돌파" — BR-09 기준(100·200·300·500·700·1000만)에 없는 숫자 ② 북쪽 바다의 등대 "300만 돌파 · 11.21 · 24일차" — 같은 화면 표(11.22 누적 3,021,447, 그날 32,118)로 계산하면 11.21 누적은 2,989,329라 돌파일은 11.22·25일차. 시안의 숫자를 화면끼리·요구사항과 맞춰 보지 않고 그럴듯하게 지어낸 것 | 사용자 "숫자 수정 가자" → ② 11.22·25일차로, ①은 기준에 맞는 최근 돌파(어느 여름날…: 감독판 100만 · 11.15 · 11일차)로 바꿈. 데스크톱·모바일 둘 다 | P056–P058 |

## 5. 새로 배운 개념 (수업에서 안 배운 것)
| 개념 | 어디에 쓰였나 | 왜 필요했나 | 배운 것만으로 하는 대안 | P번호 |
|---|---|---|---|---|
| `java.util.Properties`로 설정 파일 읽기 | DB 연결(`DBUtil`, 0-3 적용), KOBIS 키 (예정) | 키·비밀번호를 코드와 Git에서 빼기 위해. 0-3에서 알게 된 점: ① `src/main/resources` → 배포 때 `WEB-INF/classes` = **클래스패스**라서 `getClassLoader().getResourceAsStream("db.properties")`로 읽음 ② 기본 `load(InputStream)`은 ISO-8859-1 → UTF-8로 읽어야 한글이 안 깨짐 ③ 값 끝 공백을 지우지 않음 → `trim()` ④ 파일 맨 앞 BOM이 첫 키 이름에 붙음 → 떼어 냄 | 수업처럼 코드에 직접 적기 | P008, P075 |
| Chart.js (CDN) | 영화 상세 흥행 추이, 개봉 N일차 비교, 취향 리포트 (예정) | 차별점인 "관객 곡선 겹쳐 보기"를 표만으로는 전달하기 어려워서 | 표만 보여 주기 | P018 |
| JSP를 `WEB-INF/views`에 두기 | 모든 화면 (예정) | JSP를 주소로 직접 못 열게 해서 Servlet → JSP 흐름을 지키기 위해 | 수업처럼 `webapp` 바로 아래 | P008 |
| 트랜잭션 (`setAutoCommit(false)` · `commit` · `rollback`) | 하루치 10줄 저장, 영화 상세 저장, 관람 기록 + 찜 자동 해제 (예정, DQ1 결정 P034) | 여러 줄·여러 표를 바꿀 때 일부만 저장되는 것을 막기 위해 (BR-05·13) | 실패하면 그 날짜 줄을 직접 DELETE — 도중에 서버가 꺼지면 반쪽 데이터가 남음 | P032 |
| FK와 `ON DELETE CASCADE / RESTRICT` | 영화 ↔ 박스오피스·자식 표·관람 기록·찜, 회원 ↔ 관람 기록·찜 (예정, DQ1 결정 P034) | 없는 영화를 가리키는 기록이 생기지 않게, 지울 때 무엇이 같이 지워질지 DB가 정하게 | 연결 확인을 서비스 코드에서만 | P032 |
| 복합 PK | `daily_box_offices`(날짜, 영화), `wishes`(회원, 영화), 자식 표 3개 (예정, DQ1 결정 P034) | "한 번만"이라는 규칙을 키 자체로 지키기 위해 | 번호 id + UNIQUE | P032 |
| CHECK 제약 | 평점 1.0~5.0, 순위 1~10, 관객 수 ≥ 0 등 (예정, DQ1 결정 P034) | 서버 검사를 빠뜨린 코드 실수를 DB가 마지막에 막게 | 서버 검사만 | P032 |
| `INSERT … ON DUPLICATE KEY UPDATE` | 영화 기본 줄 "없으면 넣기" (예정, DQ1 결정 P034) | 자동 보충과 관리자 수집이 같은 새 영화를 동시에 넣어도 날짜 전체가 실패하지 않게 | SELECT로 확인한 뒤 INSERT + 중복 오류 잡기 | P032 |
| JSP 인코딩 두 가지 — `pageEncoding`(JSP 파일을 **읽을 때**) vs `contentType charset`(브라우저로 **보낼 때**) | 모든 JSP 첫 줄 (0-2 X7에서 확인) | 선언을 지우자 응답 헤더는 여전히 UTF-8(Tomcat 11 `conf/web.xml`이 기본으로 `response-character-encoding` UTF-8)인데도 글자가 `ê°ì` 식으로 깨짐 → Tomcat이 JSP **파일**을 ISO-8859-1로 읽어 한글 바이트가 낱글자로 쪼개진 것. 보내는 쪽만 맞아선 안 되고 읽는 쪽(`pageEncoding`)도 맞아야 함 | 수업 코드처럼 첫 줄에 늘 둘 다 적기 (지금도 그렇게 함 — 새로 쓰는 기술은 아니고 원리 확인) | P071 |
| 서블릿 필터 (`jakarta.servlet.Filter`, `@WebFilter`, `FilterChain`) | `EncodingFilter` — 모든 요청의 한글 (0-4) | 요청 인코딩은 값을 처음 꺼내기(`getParameter`) **전에** 정해야 효과가 있어서, 모든 Servlet·JSP 앞에서 한 번에 정하려고. 확인해서 알게 된 점: ① 필터가 없고 서버 설정도 없으면 POST 한글이 ISO-8859-1로 읽혀 깨짐 ② GET은 Tomcat 커넥터가 주소를 원래 UTF-8로 읽어서 안 깨짐 → 필터가 꼭 필요한 곳은 POST 폼(로그인·관람 기록) ③ `chain.doFilter`를 빠뜨리면 다음 단계로 안 넘어가 모든 화면이 빈 화면 ④ 꺼 두었던 필터를 다시 켜면 자동 다시 올림이 안 되어 Tomcat 재시작 필요(E04) | 수업처럼 Servlet마다 `request.setCharacterEncoding("UTF-8")` — 하나만 빠뜨려도 그 폼이 깨짐 | P079, P081–P084 |
| Servlet 주소 `""`(빈 문자열) vs `"/"` | `HomeServlet` 첫 주소 (0-5) | `""`는 첫 주소(`/gaekseok/`) **하나만** 받음. `"/"`는 Tomcat 기본 Servlet(정적 파일을 내주는 것) 자리를 차지해 CSS·JS와 없는 주소까지 모두 받음 → W1에서 실제로 CSS가 홈 HTML로 나가고 없는 주소가 404 대신 홈 200이 됨. 덧붙여 알게 된 것: 새로 추가한 Servlet은 자동 다시 올림으로 등록되지 않아 재시작 필요(E04), 브라우저 캐시 때문에 바뀐 응답이 안 보일 수 있음 | `/home` 같은 이름 있는 주소 + 첫 주소에 `index.jsp`를 두고 그 안에서 그 주소로 보내기 — 주소가 한 번 바뀌고 JSP 하나가 `webapp` 바로 아래에 남음 | P087–P090 |
| `web.xml` `<error-page>` (`error-code`·`exception-type`·`location`) | 공통 오류 화면 (0-6) | Tomcat 기본 오류 화면은 서버 버전과 (예외면) 스택 트레이스를 보여 줌. 알게 된 것: ① 상태 코드는 그대로 유지(404는 404) ② Servlet의 `setStatus(500)` + 직접 forward는 error-page를 부르지 않음 — `sendError()`나 잡지 않은 예외일 때만(ET-07) ③ 오류 화면 자체가 실패하면 반복하지 않고 Tomcat 기본 화면으로 끝남(ET-06) ④ `/%`처럼 앱에 오기 전에 Tomcat이 거절하는 주소는 닿지 않음(ET-08) ⑤ `metadata-complete`가 true면 주석 등록이 무시됨 | Servlet마다 try-catch로 안내 화면 — 없는 주소 404는 막지 못함 | P094–P096 |
| Bootstrap `collapse` + `d-lg-flex` 같이 쓰기 | navbar의 모바일 검색창·내 메뉴 (0-4) | 같은 마크업을 모바일(992px 미만)에서는 돋보기·햄버거 버튼으로 펼치고, 큰 화면에서는 늘 보이게 하려고. 조각에 값 넘기기(`<jsp:include>` + `<jsp:param>`)는 수업 Actiontag에서 배운 그대로 | 모바일용·큰 화면용 마크업을 두 벌 두고 `d-none d-lg-flex`로 하나씩 숨기기 (같은 검색창이 두 번 생김) | P081–P082 |

### 5.1 꼭 알아야 할 핵심 — DB 개념 5개 (P034, 사용자 요청 "무조건 알아야 하는 핵심만")

**① 트랜잭션 — "여러 SQL을 한 묶음으로: 다 되거나, 하나도 안 되거나"**
- JDBC는 기본이 자동 확정(문장 하나 실행할 때마다 바로 저장). 묶으려면 `conn.setAutoCommit(false)` → SQL 여러 개 → 모두 성공하면 `conn.commit()`, 중간에 예외가 나면 `catch`에서 `conn.rollback()` (그때까지 한 것 전부 취소)
- **같은 `Connection` 하나로 실행해야 묶인다.** DAO 메서드마다 `DBUtil.getConnection()`을 새로 열면 따로따로 저장됨 → 묶어야 하는 곳은 **서비스가 연결을 열어 DAO들에 넘겨줌** (B절 클래스 설계에 영향)
- 이 프로젝트에서 쓰는 곳 3군데: 하루치 10줄 저장(BR-05), 영화 상세 + 장르·국가·감독 저장(D1), 관람 기록 저장 + 찜 자동 해제(BR-13)

```java
conn.setAutoCommit(false);
try {
    movieDao.insertIfAbsent(conn, ...);   // 같은 conn
    boxOfficeDao.insert(conn, ...);       // 같은 conn
    conn.commit();                        // 여기서 한꺼번에 확정
} catch (SQLException e) {
    conn.rollback();                      // 전부 취소
    throw e;
}
```

**② FK (외래 키) — "자식 칸에는 부모 표에 실제로 있는 값만"**
- `daily_box_offices.movie_cd`는 `movies`에 있는 코드만 들어갈 수 있음. 없는 코드로 INSERT하면 DB가 오류를 냄
- 그래서 **넣는 순서는 부모 먼저**: 영화 기본 줄 → 박스오피스 줄. 표를 만들 때도 부모 표 먼저 (design.md 6절 순서)
- 부모를 지울 때: `CASCADE` = 자식도 같이 지워짐(영화 → 장르, 회원 → 관람 기록·찜) / `RESTRICT` = 자식이 있으면 부모를 못 지움(영화 → 박스오피스·관람 기록)

**③ 복합 PK — "두 칸을 합친 조합이 한 번만"**
- 박스오피스 (날짜, 영화): 같은 날짜에 여러 영화 OK, 같은 영화가 여러 날 OK, **같은 날 같은 영화 두 줄만 X**
- 찜 (회원, 영화): 같은 영화를 두 번 찜할 수 없음 → 찜 끄기는 `WHERE member_id = ? AND movie_cd = ?` (번호 칸이 없음)
- **칸 순서 = 인덱스 순서**: (날짜, 영화) 키는 "날짜로 찾기"에 빠르고 "영화로만 찾기"에는 못 씀 → 그래서 (영화, 날짜) 인덱스를 따로 둠

**④ CHECK — "칸 값의 조건을 DB가 검사"**
- `CHECK (rating BETWEEN 1.0 AND 5.0)` → 어기는 INSERT·UPDATE는 오류 (MySQL 8.0.16부터, 이 PC 8.0.46)
- **서버 검사를 대신하지 않는다.** CHECK에 걸리면 사용자에게는 500 오류 화면이 됨 → 칸별 안내는 서블릿 검사가 먼저 하고, CHECK는 코드 실수용 마지막 방어선
- 함정: `DECIMAL(2,1)`에 3.25를 넣으면 CHECK보다 먼저 **3.3으로 반올림돼 통과** → 소수 둘째 자리는 서버 정규식으로만 막을 수 있음 (EX-18)

**⑤ `INSERT … ON DUPLICATE KEY UPDATE` — "넣다가 키가 겹치면 오류 대신 UPDATE"**
- `INSERT INTO movies (movie_cd, movie_nm, open_dt) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE movie_cd = movie_cd` → 이미 있으면 아무것도 안 바꿈 = **"없으면 넣기"**를 SQL 한 줄로
- 함정: 이 방식으로는 반환값(`executeUpdate`)으로 새로 넣었는지 구분이 안 됨 (Connector/J 기본 설정에서 새로 넣어도, 이미 있어도 1) → "새 영화 수"는 `detail_loaded = FALSE`인 영화를 따로 세서 구함
- `INSERT IGNORE`는 쓰지 않음 — 키 중복뿐 아니라 CHECK 위반 같은 다른 오류까지 경고로 삼켜 버림

**공통 — Java에서 오류는 이렇게 보인다**
- PK·UNIQUE 중복, FK 위반 → `SQLIntegrityConstraintViolationException` (`SQLException`의 한 종류). 오류 번호 1062가 중복 → D3 "같은 날짜를 동시에 넣다 중복이면 건너뜀"은 이 예외를 잡아서 처리
- 위 다섯 개 모두 "규칙을 코드가 아니라 DB에 한 번 더 적어 두는 것" — 코드에 실수가 있어도 잘못된 데이터가 저장되지 않음
| 제약에 이름 붙이기 (`CONSTRAINT chk_wr_rating CHECK …`) | `db/001_init.sql` 모든 FK·UNIQUE·CHECK | 오류 메시지에 이름이 나와 어느 규칙에 걸렸는지 바로 보임 (`Check constraint 'chk_wr_rating' is violated`) | MySQL이 붙이는 자동 이름(`watch_records_chk_1`) | P042 |
| `information_schema`로 구조 조회 | `db/test/001_check.sql` B절 | 만든 표·칸·FK·CHECK·인덱스가 설계와 같은지 SQL로 한 번에 확인 | `DESC 표`·`SHOW CREATE TABLE`을 표마다 실행 | P043 |
| mysql 명령줄 실행 (`-e "source"` / `< 파일`, `--force`) | 001 실행·확인 스크립트 실행 | 비밀번호를 사용자가 직접 입력하고, 스크립트 전체를 한 번에 실행 | Workbench에서 파일 열어 실행 | P044–P046 |
