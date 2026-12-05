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
| DTO (**02에서 지움**, P115) | `com.boxoffice.dto.TableInfo`·`DbStatus` | `TableInfo`는 표 한 줄(이름·한글 설명), `DbStatus`는 DB 이름·버전·시각(문자열)·표 목록과 `getTableCount()` | DAO가 `ResultSet`을 화면까지 들고 가지 않고 값만 옮기기 위해. JSP가 getter 이름으로 읽음(`${status.tableCount}`). 시각을 SQL `DATE_FORMAT`으로 문자열로 받아 EL에 `T`가 붙지 않게 (수업은 `model` 패키지, 여기는 design 3절대로 `dto`) | P088–P090 |
| DAO (**02에서 지움**, P115) | `com.boxoffice.dao.DbStatusDao` | `getStatus()`: 연결 하나로 SQL 두 개(상태 1줄, `information_schema` 표 목록)를 실행해 DTO에 담음. 실패는 `SQLException` 그대로 던짐 | 화면에 무엇을 보여 줄지는 Servlet이 정하게 하려고 DAO는 잡지 않음. 연결·문장·결과를 try-with-resources로 닫음 → 요청 20번 뒤에도 MySQL 연결 수 그대로(HT-04). 필드가 없어 여러 요청이 같이 써도 안전 | P088–P090 |
| Servlet (0-5, 02에서 홈으로 바꿈) | `com.boxoffice.controller.HomeServlet` | `@WebServlet("")` 첫 주소. DAO 결과를 `status`로 담고, 실패하면 `log()` + 상태 500 + `dbError` → 어느 쪽이든 `home.jsp`로 forward | 수업 Servlet처럼 `ServletException`으로 던지면 Tomcat 기본 500 화면에 스택 트레이스가 보여서 같은 화면 안내로. forward가 마지막 줄이라 `return`은 두지 않고 규칙만 주석으로. `serialVersionUID`는 Eclipse 노란 경고(HttpServlet이 Serializable) 때문 | P088–P090 |
| 화면 (0-5, 02에서 홈으로 바꿈) | `WEB-INF/views/home.jsp` | 공통 조각을 끼우고 `c:choose`로 실패 / 표 0개 / 정상 세 갈래, 표 목록은 `c:forEach` | Servlet이 담은 값만 출력(스크립틀릿 없음), 모든 값은 `<c:out>`. 2단계 홈에서 박스오피스로 바뀜. 0-4 임시 `index.jsp`는 지움(커밋 `9f28368`에 남음) | P088–P090 |
| 설정 | `src/main/webapp/WEB-INF/web.xml` | 오류 상태(400·404·405·500)와 잡지 않은 예외(`Throwable`)를 `error.jsp`로 보냄. Servlet·Filter 등록은 하지 않음 | 주석(`@WebServlet`)으로는 "오류 때 보여 줄 화면"을 적을 수 없어서 이것만 둠(0-2 G6에서 "필요해지면 추가"로 미뤘던 것). `metadata-complete="false"`를 빼먹으면(true) 주석 등록이 모두 무시되므로 이유를 주석에 적음 | P094–P096 |
| 화면 | `WEB-INF/views/error.jsp` | Tomcat이 request에 담아 주는 `jakarta.servlet.error.status_code`만 EL로 읽어 "오류 N" + 404 / 그 밖 두 갈래 문구 + [홈으로] | Servlet 없이 JSP 하나로 끝나서 오류 처리 중 또 오류가 날 곳이 적음. 예외 이름·메시지는 일부러 안 꺼냄(원인은 서버 로그) | P094–P096 |
| API | `api.KobisClient` · `KobisParser` · `KobisException` · `util.ApiConfig` | 호출 → `faultInfo` 확인 → JSON을 DTO로. 실패는 `KobisException`(종류 + 우리 문구) 하나로 | 수업 `MovieSearchUtil`처럼 한 메서드에 다 넣지 않고 "부르기"와 "읽기"를 나눔 — 읽기만 저장한 샘플로 시험할 수 있음. 원래 예외를 넘기지 않는 것은 404 때 키가 든 주소가 메시지에 들어가기 때문(실측) | P104–P105 |
| DTO | `Movie` · `DailyBoxOffice` · `CollectLog` · `CollectStatus` · `CollectResult` | 표 한 줄 / 현황 숫자 / 수집 한 번의 결과 | 날짜는 `LocalDate`. 화면 글자(`2026.06.01`)는 getter에서 만듦 — JSTL `fmt:formatDate`가 LocalDate를 못 받음 | P104–P105 |
| DAO | `MovieDao` · `BoxOfficeDao` · `CollectLogDao` | 서비스가 준 `Connection`으로 SQL만 | 0-5 DAO는 연결을 직접 열었지만, 두 DAO를 한 트랜잭션으로 묶으려면 같은 연결이어야 해서 | P104–P105 |
| Service | `CollectService` | 날짜 반복, 건너뜀, 트랜잭션, 연속 실패, 동시에 하나 | 처음 생긴 Service 층 — 여러 DAO·API를 묶는 규칙이 있어서. Servlet은 검사와 이동만 | P104–P105 |
| Servlet·화면 | `CollectServlet` · `admin/collect.jsp` | GET 현황, POST 검사 → 수집 → redirect. 결과는 세션에 잠깐 담아 한 번만 보임 | 새로고침으로 다시 수집되지 않게(PRG) | P104–P105 |
| Service | `BoxOfficeService` | `load(date)`: 저장된 첫날·끝날을 읽고 볼 날짜를 정함 → `fillDay`로 없으면 받음 → 그날·전날 10줄에 공동·N일차·역주행·전날 비교를 붙여 `BoxOfficePage` 하나로 | 홈과 날짜별이 같은 규칙을 쓰므로 한 곳에. Servlet은 부르고 forward만, JSP는 계산하지 않고 보여 주기만 | P115–P116 |
| Service | `ReleaseDay` | 개봉일·처음 10위에 든 날·보려는 날 → 개봉 전 / N일차 / 재개봉 / 개봉일 미상 | BR-06을 DB 없이 계산해서 03 상세·06 비교도 그대로 쓰고, 경계(1년, 윤년)를 따로 확인할 수 있음 | P115–P116 |
| Service | `RetryGuard` | 자동 보충이 실패한 시각을 기억해 10분 동안 다시 부르지 않게 함 | KOBIS가 안 될 때 화면마다 최대 15초를 기다리지 않게. 여러 요청이 같이 쓰는 값이라 `volatile`·`ConcurrentHashMap`. 시간을 넣어 확인하려고 `CollectService`에서 떼어 냄 | P115–P116 |
| Service | `CollectService.fillDay` (바뀜) | 돌려주는 값이 `null` 하나에서 `FillResult` 6가지로 | `null`이 "이미 있음·범위 밖·받는 중"을 모두 뜻해서 화면이 무엇을 말해야 할지 알 수 없었음 | P115–P116 |
| Service | `CollectService.fillRecent` | 마지막 날을 `fillDay`로 받고, 되면 최근 7일의 빈 날을 하나씩 `fillDay` | 화면을 안 연 날이 비면 N일차 비교 선이 끊김. 이미 있는 규칙(잠금·10분 쉬기·기록)을 그대로 쓰려고 `fillDay`를 되풀이. 마지막 날이 먼저라 KOBIS가 안 되면 한 번만 기다림 | P121 |
| Filter | `EncodingFilter` (바뀜) | 깨진 주소 글자를 먼저 꺼내 보고 400으로 끝냄 | JSP 안에서 처음 꺼내다 예외가 나면 500이 됨 — 보낸 쪽 잘못은 400 | P121 |
| DTO | `MovieSearch` · `MovieRow` · `MovieListPage` | 주소 값 다듬기 / 목록 한 줄 / 목록 화면 | 다듬는 규칙(100자, 쪽 번호, 이스케이프)을 한곳에 두어 DB 없이 확인. 쪽 링크에 조건을 다시 붙이는 것도 여기서 | P124 |
| DTO | `MovieDetailPage` · `TrendRow` | 상세 화면 / 추이 한 줄 또는 10위 밖 구간 | JSP는 줄 종류만 보고 그림. "지금 5위" 같은 글자는 getter에서 | P124 |
| DAO | `MovieDao.count`·`search`·`findByCode`, `BoxOfficeDao.findByMovie`·`findTopDays` | 고른 조건만 `WHERE`에 붙이고 값은 모두 `?`, 정렬은 정해 둔 3가지 중 하나 | 조건 조합마다 SQL을 따로 두지 않으면서 입력을 이어 붙이지 않음(NFR-02). 정렬 끝에 제목·코드를 더해 쪽이 겹치지 않음 | P124 |
| Service | `MovieService` | 편수 세기 → 20편, 상세 조립(숫자 4개·구간·N일차) | `build`를 DB와 나눠 경계(30·31일, 저장 안 된 날)를 확인 | P124 |
| Service | `ReleaseDay.reissueStart` | 저장된 날로 30일 넘게 쉰 뒤 다시 든 날을 찾음 | 두 번째 재개봉이 첫 재개봉부터 세어져 310일차가 나왔음 | P124 |
| Servlet | `MovieListServlet` · `MovieDetailServlet` | 값 받기 → 서비스 → forward / 없는 영화 404 | 02의 Servlet과 같은 모양 | P124 |
| 화면 | `movies.jsp` · `movie-detail.jsp` · `assets/js/trend.js` | 목록·상세·차트 | 차트는 화면의 표를 읽어 그림 — 값을 두 번 만들지 않고, 차트가 안 떠도 표가 남음 | P124 |
| DTO | `Milestone` · `MilestoneNews` · `CompareMovie` · `CompareRow` · `ComparePage` | 돌파 기준 하나 / 홈의 한 줄 / 고른 영화 / 비교 표 한 줄 / 비교 화면 | 빈 칸의 이유("아직"·"10위 밖"·"자료 없음")를 값과 함께 들고 다님 | P128 |
| Service | `MilestoneRule` | 흥행 추이를 앞에서부터 읽어 기준 6개를 처음 넘은 곳을 찾음 | 10위 밖 구간(gap)이 추이에 들어 있어 "전날 줄이 있는가"와 "안 받은 날이 낀 것인가"를 한 번에 앎 | P128 |
| Service | `CompareService` | 주소의 코드 다듬기 → 영화마다 "N일차 → 그날" 표 → 줄 맞추기 | 03의 `MovieService.build`가 만든 일차를 그대로 써서 상세와 비교의 N일차가 어긋나지 않음 | P128 |
| DAO | `BoxOfficeDao.findRecentPassed`, `MovieDao.findOpened`·`findSharedOpenDay` | 최근 돌파 영화 / 예시용 | 하루 전 줄과 자기 자신을 잇는 JOIN으로 "그 사이에 넘었는가"를 SQL 한 번에 | P128 |
| Servlet | `CompareServlet` | 값 받기 → forward | 02·03과 같은 모양 | P128 |
| 화면 | `compare.jsp` · `assets/js/compare.js` | 비교 화면·차트 | 고른 영화는 주소에만 있어 빼기·담기·탭이 모두 링크 | P128 |
| DTO | `Member` · `LoginMember` · `JoinForm` | members 한 줄 / 세션에 담는 네 가지 / 가입 입력값과 칸별 안내 | 해시가 든 `Member`를 세션·화면에 내보내지 않으려고 나눔 | P133 |
| DAO | `MemberDao` | 아이디로 찾기, 넣기 | role을 SQL에 안 적어 가입으로 관리자가 될 길이 없음 | P133 |
| Service | `MemberService` | 검사 → 해시 → 저장 / 해시 비교 | 없는 아이디도 해시를 한 번 비교해 시간으로 드러나지 않게. 검사(`check`)와 비교(`match`)는 DB 없이 확인 | P133 |
| Servlet | `JoinServlet` · `LoginServlet` · `LogoutServlet` | 화면 / 처리 뒤 redirect | 가입과 로그인의 마무리(`finish`)를 같이 써서 세션 번호 바꾸기를 빠뜨리지 않음 | P133 |
| Filter | `LoginFilter` | `/my/*`·`/admin/*`을 요청마다 확인 | 서블릿마다 적으면 하나만 빠뜨려도 뚫림. 앞으로 만들 회원 화면도 저절로 보호 | P133 |
| Filter | `NoStoreFilter` | 화면 응답을 브라우저가 보관하지 않게 (`/assets/` 빼고) | 머리 메뉴가 모든 화면에 있어 화면마다 적지 않고 한 곳에서. `LoginFilter`의 같은 줄은 일부러 남김(필터 순서가 정해져 있지 않아 회원 화면은 혼자서도 지켜지게) | P135 |
| 화면 | `assets/js/form-lock.js` | `data-lock-once` 폼의 버튼을 한 번 누르면 잠금 | 가입 화면 안에 있던 스크립트를 파일로 빼 로그인과 같이 씀 | P135 |
| DTO | `WatchRecord` · `WatchRow` · `WatchPage` · `WatchForm` · `WishRow` · `MyMovie` | 기록 한 줄 / 목록 한 줄 / 목록 화면 / 입력값과 안내 / 찜 한 줄 / 상세의 내 상태 | 적은 글자(`WatchForm`)와 저장할 값(`WatchRecord`)을 나눠, 오류 때 적은 그대로 되보여 줌 | P137 |
| DAO | `WatchRecordDao` · `WishDao` | 기록·찜 | 한 건을 다루는 SQL마다 `member_id = ?` — 서블릿이 잊어도 남의 것은 0줄 | P137 |
| Service | `WatchService` · `WishService` | 검사, 저장 트랜잭션, 관람 시점 / 켜기·끄기 | 트랜잭션 시작·되돌리기를 `inTransaction` 하나에 모아 쓰기·고치기가 같이 씀 | P137 |
| Servlet | `WatchListServlet` · `WatchEditServlet` · `WatchDeleteServlet` · `WishServlet` · `MyMovieServlet` · `MyPage` | 화면 / 처리 뒤 redirect / 같이 쓰는 것 | 쓰기와 고치기는 폼과 검사가 같아 한 서블릿. 회원 번호는 `MyPage.memberId`로만 꺼냄 | P137 |
| 화면 | `my/watched.jsp` · `watch-edit.jsp` · `watch-delete.jsp` · `wish.jsp` | 회원 화면 | 모바일에서 줄을 grid로 바꾸므로 `role`을 적어 표라는 뜻을 남김 | P137 |
| Service | `EndingRule` | 종료 임박 판단(BR-08) | DB 없이 계산만 해서 확인 클래스로 경계(50%·14일·50개)를 모두 돌려 봄. 숫자 기준은 상수로 이름을 붙여 근거를 주석에 | P144 |
| DTO | `EndingAlerts` · `WishRow`(고침) | 홈 카드 / 찜 한 줄에 판단 재료와 결과 | 재료는 DAO가 한 번의 SQL로, 결과는 규칙이 채움 — JSP는 글자만 꺼냄 | P144 |
| DTO | `ReportPage` · `Share` | 리포트 화면 / 한 줄 | 막대 폭을 DTO가 숫자로만 만들어 `style`에 다른 글자가 들어갈 길을 없앰 | P149 |
| DAO | `ReportDao` | 리포트 재료 | 영화마다 마지막 평점을 "더 늦은 기록이 없는 줄"(`NOT EXISTS`)로 고름 — 같은 날 두 번이면 번호가 큰 것 | P149 |
| Service | `ReportRule` · `ReportService` | 계산 / 읽기 | 07 `EndingRule`과 같은 나눔 — 계산은 DB 없이 확인 클래스로, 서비스는 읽어서 넘기기만 | P149 |
| Service | `GenreShare` | 장르 비율·"그 밖" | 08과 09가 같은 규칙이라 한 곳으로 — 리포트를 고치지 않고도 확인 클래스 31개가 그대로 통과 | P159 |
| DTO·DAO·Service | `MonthRow` · `LongRunRow` · `StatsPage` · `StatsDao` · `StatsRule` · `StatsService` | 통계 | 08과 같은 나눔 — 계산은 DB 없이, 서비스는 읽어서 넘김. 장르 합계 SQL은 08 것을 그대로 씀 | P159 |
| Servlet·화면 | `StatsServlet` · `stats.jsp` | `/stats` | 누구나 보는 화면이라 필터 밖. 기간은 GET 주소에 남아 공유·새로고침해도 같음 | P159 |
| 화면 | `member/join.jsp` · `member/login.jsp` · `navbar.jsp`(바뀜) | 폼, 머리 메뉴 | 비밀번호 칸은 늘 비움, 로그아웃은 POST 버튼 | P133 |
| 설정 | `web.xml` `session-config` | 쿠키 `HttpOnly`·`SameSite=Lax`, 세션 30분 | 스크립트·다른 사이트가 세션을 쓰기 어렵게 | P133 |
| DTO | `BoxOfficeRow` · `BoxOfficePage` · `FillResult` | 순위표 한 줄 / 화면 하나 / 받아 본 결과 | JSTL이 `LocalDate`·쉼표 숫자를 브라우저 언어대로 바꿔서, 화면 글자를 getter에서 만들어 어디서나 같은 모양으로 | P115–P116 |
| DAO | `BoxOfficeDao.findByDate`·`findFirstDay`·`findLastDay`, `MovieDao.findGenres`·`findDirectors` | 그날 10줄을 영화와 조인해 한 번에 읽음. 줄마다 "처음 10위에 든 날"은 서브쿼리로 | 영화마다 SELECT를 또 하지 않게(10줄이면 10번 → 1번). 정렬은 순위 → 관객 → 매출 → 코드라 공동 순위도 늘 같은 순서 | P115–P116 |
| Servlet | `HomeServlet`(바뀜) · `BoxOfficeServlet` | `service.load(…)` → `box` 또는 `dbError` + 500 → forward | 날짜 검사를 서비스에 두어 두 Servlet이 똑같이 짧음. 이상한 날짜를 400으로 막지 않고 볼 수 있는 화면을 줌 | P115–P116 |
| 화면 | `home.jsp`(바뀜) · `boxoffice.jsp` · `common/rank-table.jsp` · `common/rank-changes.jsp` | 순위표와 달라진 순위는 조각 하나를 두 화면이 같이 끼움 | 표를 두 벌 두면 한쪽만 고치게 됨. 조각은 request의 `box`를 그대로 읽음 | P115–P116 |
| 설정 | `src/main/resources/db.properties.example` | DB 주소(3306·boxoffice·UTF-8·Asia/Seoul)·사용자 예시, 비밀번호 칸은 비움 | 진짜 파일(`db.properties`)은 Git에서 빼고 예시만 올려, 다른 PC에서도 복사해 값만 채우면 되게 | P068–P069 |

## 3. 외부 API → JSON 파싱 → DB 저장 흐름
<!-- 요청 주소 만들기 → 응답 받기 → JSON에서 필요한 값 꺼내기 → DTO → INSERT, 중복은 어떻게 막았나 -->

## 4. AI 코드에서 이상하거나 불필요했던 부분
| 날짜 | 파일 | 발견한 점 | 조치 | P번호 |
|---|---|---|---|---|
| 2026-12-01 | (수업) MyDiary `MemberDAO.login` | `BCrypt.checkpw`가 주석으로 막혀 있어 **비밀번호가 틀려도 로그인됨**. 04에서 이 코드를 그대로 옮기면 안 됨. 로그인 뒤 세션 번호를 바꾸지 않고, 로그아웃이 GET 링크인 점도 다르게 함 | 04 가이드에 반영 | P130 |
| 2026-12-01 | `compare.jsp`·`gaekseok.css` | AI 코드에서 EL 예약어 `empty`를 이름으로 씀(500, E10), 두 줄에서 자르는 링크에 여백을 줘 셋째 줄이 보임 | 고침 | P128 |
| 2026-12-01 | `movies.jsp`·`gaekseok.css` | AI 코드에서 106자 제목이면 개봉연도까지 잘려 BR-18을 어김, 위치 표시가 두 줄, 링크 높이 29~43px | 화면을 보고 고침 | P124 |
| 2026-11-30 | `common/rank-changes.jsp`·`gaekseok.css` | AI가 긴 제목 규칙(E8)을 순위표에만 넣음 → 달라진 순위 목록에서 106자 제목이 5줄, "전날 / 9위"가 중간에서 끊김. 샘플(P114) 때도 표만 쟀음 | 목록에도 두 줄 자르기 + `white-space: nowrap` (P116) | P116 |
| 2026-11-30 | 02 계획·코드 | AI가 수업 밖 문법(스트림·람다·enum·`ConcurrentHashMap`·`Instant` 등)을 쓰면서 **미리 알리지 않음**(CLAUDE.md "배우지 않은 기술을 쓰기 전에는 먼저 알리고"). favicon(체크리스트 4절 02 항목)을 가이드·계획에 넣지 않음 | 5절에 남기고 P116에 알림. 반복문으로 바꿀지는 사용자 선택 | P116 |
| 2026-11-30 | `KobisParser`·`MovieDao`·`CollectServlet` | 01 전체 점검에서 찾음: `20260230`을 조용히 2026-02-28로 바꿈(R3), 악센트만 다른 이름이 오면 상세가 계속 실패(R4), 기간 하한이 없음(R2) | 모두 고치고 확인 (CT-26~28) | P112–P114 |
| 2026-11-30 | `CollectService`·RQ1·K17 | "같은 날짜를 다시 불러도 같다"(표본 1일, 몇 시간 간격)를 근거로 건너뛰기만 둠 → 실제로 값이 바뀌는 것을 11-23 기록과 비교해 확인 (E09). 공동 순위(E08)에 이어 **적은 표본을 규칙으로 삼은 두 번째 사례** | R1 낮 12시 기준 (P114) | P112–P114 |
| 2026-11-30 | `db/001`(UNIQUE)·`KobisParser` | 실측 83일에 동순위가 없다고 "늘 없다"로 보고 DB 제약과 검사를 둠 → 실제 공동 2위인 날을 저장하지 못함. 오류 문구도 두 원인을 하나로 묶어 어느 쪽인지 안 보임 | 002로 제약을 풀고 검사·문구를 나눔 (E08) | P108–P110 |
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
| 트랜잭션을 서비스에서 묶기 (`setAutoCommit(false)`·`commit`·`rollback`) | `CollectService.saveDay`·`saveDetail` (01) | 하루 10줄이 모두 저장되거나 모두 안 되게. 한 줄만 남으면 그 날짜가 "이미 있음"이 되어 영영 안 채워짐 | 한 줄씩 저장 — 도중 실패를 되돌릴 수 없음 | P034, P105 |
| `AtomicBoolean.compareAndSet` | `CollectService.run` (01) | 확인과 바꾸기를 한 번에 해서 두 요청이 같이 통과하지 못하게 (BR-17). `finally`에서 반드시 풀어 줌 | `boolean` 변수 — 거의 동시에 오면 둘 다 통과할 수 있음 | P105 |
| `PreparedStatement.addBatch`·`executeBatch` | `MovieDao`·`BoxOfficeDao` (01) | 같은 문장을 10줄 모아 보냄 | 반복문에서 `executeUpdate` | P105 |
| 세션에 담아 한 번만 보여 주기 (flash) | `CollectServlet` (01) | redirect하면 request 값이 사라지므로 | redirect 주소에 값을 붙이기 — 주소를 고치면 결과를 꾸며 낼 수 있음 | P105 |
| `java.util.logging.Logger` | `CollectService` (01) | Servlet의 `log()`는 Service에서 못 씀 | `System.out.println` | P105 |
| `DateTimeFormatter`의 `ResolverStyle.STRICT` | `KobisParser` (01 전체 점검) | 기본(SMART)은 없는 날짜 20260230을 그 달 마지막 날로 바꿔 버림. STRICT는 오류로 알림 — 이때 연도는 `yyyy`가 아니라 `uuuu` | 받은 글자와 다시 만든 글자를 비교 | P114 |
| `enum` (정해진 이름만 쓰는 타입) | `FillResult`, `ReleaseDay.Kind`, 01의 `KobisException.Kind` (미리 알리지 않음) | 결과 종류를 글자로 적으면 오타를 컴파일러가 못 잡음 | `"SAVED"` 같은 문자열 상수 | P116 |
| 람다·스트림 (`stream().filter(r -> …).forEach(…)`, `anyMatch(BoxOfficeRow::isReissue)`, `Map.merge`) | `BoxOfficeService`·`BoxOfficePage` (02, 미리 알리지 않음) | 조건에 맞는 줄만 골라 담는 코드를 짧게 | `for` + `if` + `add` — 결과는 같음 | P116 |
| `volatile`·`ConcurrentHashMap` | `RetryGuard` (02, 미리 알리지 않음) | 여러 요청(스레드)이 같은 값을 동시에 읽고 씀. `volatile`은 한 요청이 바꾼 값을 다른 요청이 바로 보게, `ConcurrentHashMap`은 동시에 넣어도 안 깨지게 | `synchronized` 메서드 | P116 |
| `Instant`·`Duration` | `RetryGuard` (02, 미리 알리지 않음) | "언제까지"와 "얼마 동안"을 다른 타입으로 — 10분을 600000으로 적지 않음 | `System.currentTimeMillis()` + 숫자 | P116 |
| `String.format("%,d", n)` | `BoxOfficeRow` (02, 미리 알리지 않음) | 쉼표 숫자. `fmt:formatNumber`는 브라우저 언어에 따라 모양이 바뀜(NFR-10) | `fmt:setLocale` + `fmt:formatNumber` | P116 |
| `ChronoUnit.DAYS.between`·`plusYears` | `ReleaseDay`·`BoxOfficeService` (02) | N일차·1년 계산을 윤년·월말까지 맞게 | 밀리초를 빼서 86400000으로 나누기 | P116 |
| `static`으로 함께 쓰는 객체 (`RUNNING`·`GUARD`) | `CollectService` (01·02) | Servlet마다 서비스 객체가 따로 생겨도 "하나만"이어야 하는 것 | `ServletContext` 속성 | P116 |
| SQL 안의 SELECT (상관 서브쿼리) | `BoxOfficeDao.FIND_BY_DATE` (02) | 줄마다 그 영화가 처음 10위에 든 날을 한 번에 | 영화마다 SELECT를 한 번 더 | P116 |
| CSS grid, `-webkit-line-clamp` | `gaekseok.css` (02, 미리 알리지 않음) | 표와 옆 목록의 2열 배치, 긴 제목을 두 줄에서 자르기 | Bootstrap `row`·`col` / `text-truncate`(한 줄만) | P116 |
| Chart.js 막대 + 선 (CDN 4.4.4) | `trend.js` (03, Q9에서 채택) | 날짜별 흐름을 한눈에. `null`을 넣으면 그 날은 비고 선이 끊김 | 표만 보여 주기 | P124 |
| 조건에 따라 SQL 조립 (`StringBuilder` + 값 목록) | `MovieDao.where` (03) | 고른 조건만 붙임. `?` 개수와 값 순서가 같아야 함 | 조건 조합마다 SQL을 따로 두기 | P124 |
| `LIKE … ESCAPE '!'` | `MovieSearch.getLikeValue` (03) | `%`·`_`를 글자 그대로 찾게 | 다 읽어 와 Java에서 거르기 | P124 |
| `LIMIT ? OFFSET ?`, `GROUP_CONCAT`, `GROUP BY` 서브쿼리 | `MovieDao.search` (03) | 20편만 읽기 / 장르를 한 줄로 / 영화마다 누적·최고 순위 | 전부 읽고 Java에서 나누기, 영화마다 SELECT | P124 |
| `<script defer>` | `movie-detail.jsp` (03) | 화면을 먼저 그리고 적힌 순서대로 실행 — 차트를 못 받아도 다음 스크립트는 돎 | `</body>` 바로 앞에 두기 | P124 |
| Bootstrap `stretched-link` | 순위표·목록 (03) | 글자만 있는 링크의 누르는 자리를 칸 전체로 (44px) | 링크에 여백 주기 | P124 |
| `java.text.Normalizer` (NFC) | `MovieSearch` (03 전체 점검) | 같은 글자인데 자모로 나뉘어 온 한글(NFD)을 합쳐야 찾을 수 있음 | 그대로 두기 (그 글은 못 찾음) | P126 |
| Chart.js 여러 선·축 뒤집기 (`reverse`) | `compare.js` (06) | 1위가 위로 오게, 점선으로도 구분 | 표만 보여 주기 | P128 |
| 같은 표끼리 JOIN (전날 줄과 잇기) | `BoxOfficeDao.RECENT_PASSED` (06) | 전날 누적과 그날 누적을 한 줄에서 비교 | 모두 읽어 Java에서 비교 | P128 |
| `<details>`·`<summary>` | `compare.jsp` (06) | 긴 표를 스크립트 없이 접고 펴기 | 늘 펼쳐 두기 | P128 |
| `request.changeSessionId()` | `LoginServlet.finish` (04) | 로그인 전에 남이 심어 둔 세션 번호를 못 쓰게 | `invalidate()` 뒤 새 세션 — 보려던 주소를 옮겨 담아야 함 | P133 |
| 쿠키 `SameSite`·`HttpOnly` (`web.xml`) | 세션 쿠키 (04) | 다른 사이트의 폼이 보낸 POST에 로그인이 실리지 않게 | 폼마다 토큰 | P133 |
| `Cache-Control: no-store` | `LoginFilter` (04) | 로그아웃 뒤 뒤로 가기로 회원 화면이 보이지 않게 | 화면마다 헤더 적기 | P133 |
| `Statement.RETURN_GENERATED_KEYS` | `MemberDao.insert` (04) | 방금 넣은 회원 번호로 바로 로그인 | 아이디로 다시 찾기 | P133 |
| `codePointCount` (글자 수 세기) | `MemberService` (04), `MovieSearch` (03) | 이모지는 `length()`로 2라 DB의 글자 수와 다름 | `length()` — 이모지 닉네임이 짧게 제한됨 | P133 |
| `SELECT … FOR UPDATE` (줄 잠금) | `MemberDao.lock` (05) | 같은 회원의 저장을 한 번에 하나씩 — 같은 날 두 번 기록과 교착을 막음 | UNIQUE 키를 더하기 — 표를 바꿔야 함 |  P137 |
| 람다와 함수형 인터페이스 (`conn -> { … }`) | `WatchService.inTransaction` (05) | 트랜잭션 시작·commit·rollback을 한 번만 적음 | 메서드마다 try/catch/rollback을 되풀이 | P137 |
| `BigDecimal` | `WatchRecord.rating` (05) | 소수 첫째 자리를 정확히 (DB `DECIMAL(2,1)`과 짝) | `double` — 3.3이 정확히 담기지 않음 | P137 |
| `enum`으로 결과 돌려주기 | `WatchService.Saved`, `WishService.Result` (05) | 저장됨·같은 날·없음·회원 없음을 이름으로 구분 | 숫자·문자열 | P137 |
| `Comparator` 이어 붙이기 (`comparingInt(...).reversed().thenComparing(...)`) | `EndingRule.URGENT` (07) | "10위 밖 오래된 순, 그다음 많이 준 순"을 한 줄로 | `compareTo`를 직접 구현 | P144 |
| CSS `display: contents` · `order` | `gaekseok.css` 홈 옆 칸 (07) | 휴대폰에서만 카드를 TOP 10 위로 — HTML은 그대로 | 카드를 두 번 쓰고 하나씩 숨김 | P144 |
| `RoundingMode.HALF_UP` (`BigDecimal.divide`) | `ReportRule` 평균 평점 (08) | 4.15를 4.2로 — 실수(`double`)는 4.1499…로 내려갈 수 있음(샘플에서 실제로 4.1이 나옴) | `Math.round(x * 10) / 10.0` | P149 |
| `YearMonth` | `StatsRule.pickMonth`, `MonthRow` (09) | "2026-08" 같은 달을 날짜 없이 — 그달 날 수(`lengthOfMonth`)로 덜 찬 달을 앎 | 문자열을 잘라 숫자로 | P159 |
| `Predicate`(조건을 넘기기) | `GenreShare.foldRest` (09) | "3% 미만은 그 밖"의 기준을 08(나 또는 대중)·09(대중만)이 각자 넘김 | 메서드를 둘로 | P159 |
