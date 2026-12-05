# 객석 — JSP 기반 외부 Open API 활용 웹 서비스 (웹서비스 개발 과제)

> 이 파일은 Claude Code가 세션마다 자동으로 읽는다. `[ ]`로 표시한 곳은 아이디어 회의·PRD 확정 뒤 채운다.
> 진행 방식은 React 체험판 과제(`Desktop\React project`, 2026-11-02 ~ 11-16)에서 쓰며 다듬은 것을 JSP 백엔드에 맞게 옮겼다. 규칙이 왜 생겼는지는 `React project/기말 시작 세트/HANDOFF.md` 4절.

- **과제 안내문**: `records/assignment.md` (뒷부분·보고서 양식이 나오면 덧붙임)
- **기간**: 2026-11-19 시작, **마감 2026-12-05** (P001)
- **보고서**: 양식 `records/report-template.md` (2026-12-02, P154). 재료는 `records/`에 모으고, 양식 목차 ↔ 파일 매핑과 최종 화면 캡처 목록은 `records/README.md`
  - **교수님 중점 (P154)**: ① **왜 만드냐·어떻게 만드냐 — 배경이 가장 중요** (1.1 목적·배경, 설계·구현 과정) ② **최종 서비스 화면은 보고서만 보고 동작을 전부 알 수 있을 만큼 꼼꼼하게** (동작마다 캡처 + 설명)
- **PRD**: `PRD.md` — 무엇을·왜·누구를 위해·어디까지
- **단계 문서 (AI-SDLC)**: `docs/requirements.md` → `docs/design.md`(DB·백엔드·화면) + `docs/api-spec.md`(외부 Open API·서블릿 주소) → 코드 → `docs/test-cases.md`. 단계마다 AI 초안 → 사용자 검토 → 확정. 확정 문서도 바뀔 수 있다 — 바꾸면 버전을 올리고 변경 기록(무엇을·왜·P번호)을 문서 안에 남긴다
- **요청 단위 설계서**: `spec/` — 기능 하나에 파일 하나
- **예외 체크리스트**: `docs/exception-checklist.md`
- **기록**: `records/` — `prompt-log.md`는 훅이 쓰므로 직접 고치지 않는다. 로컬에만 두고 커밋하지 않는다(`.gitignore`, P201)

## 주제
[아이디어 회의 후 확정 — `records/01_planning.md` §3]
- 연구실 웹사이트 기말 프로젝트와는 **별개 주제** (P002)
- **영화 박스오피스 분석 + 내 관람 기록** (KOBIS Open API) 선택 (P003)
- 차별점 확정 (P004): ⑧ 상영 종료 임박 경고(편의) + ①② 개봉 N일차 흥행 비교·관객 돌파 기록(분석) + ④ 내 취향 리포트(개인화). 한계: 일별 박스오피스는 하루 10위까지 — 설계 때 대응 결정
- **KOBIS 약관 (P021–P025)**: 제6조 ② 결과 저장 금지와 과제의 DB 저장이 충돌 → 서비스는 로컬에서만 실행하는 학습용, **서비스로 배포하기 전에 KOFIC에 먼저 문의**. GitHub 저장소는 공개로 전환(P200, 사용자 결정. 소스 코드·문서만 올리고 KOBIS 원본 응답·키·DB 자료는 올리지 않음). 모든 화면 푸터에 출처 표시. 키는 `src/main/resources/api.properties`(Git 제외)
- 교수님 평소 안내 (P003): "편의성을 위해 무엇인가 추가가 되어야 의미가 있다" — 기존 사이트와의 **차별점·편의 기능**을 기능 목록에 분명히 표시한다

## 기술과 폴더
- 과제가 정한 기술: **Maven, JSP, Servlet, JSTL, JDBC, MySQL, Bootstrap**, JSON 파싱
- **개발 환경 (2026-11-23 PC에서 확인, P007)** — 수업 실습 `C:\Users\USER\eclipse-workspace\MyDiary`(Maven, 11/18)와 같은 구성을 기준으로 한다
  - IDE: Eclipse 4.40 (`C:\eclipse`) — Maven은 Eclipse 내장(m2e)으로 실행. 명령줄 `mvn`은 PATH에 없음
  - WAS: Tomcat 11.0.25 (`C:\apache-tomcat-11.0.25-windows-x64\apache-tomcat-11.0.25`) → **`jakarta.*`** (Servlet 6.1, JSP 4.0, JSTL 3.0 — taglib `uri="jakarta.tags.core"`)
  - Java: `maven.compiler.release` 17 (MyDiary와 같음). JAVA_HOME은 JDK 21, JDK 26·11도 설치돼 있음
  - DB: MySQL 8.0, 이 PC는 **3306** 포트 (MyDiary 코드의 3307은 다른 PC 설정으로 보임). 드라이버 `mysql-connector-j` 9.3.0
  - 외부 API 호출·JSON: 수업 방식 그대로 **`HttpURLConnection` + `org.json`** (DreamTour 실습의 OMDb 영화 검색)
  - 화면: Bootstrap 5.3.3 + Bootstrap Icons (CDN), `<jsp:include>`로 header·navbar·footer 나누기
  - 수업 코드 스타일: `@WebServlet` 주석, `DBUtil`(DriverManager) + DAO + model, 서블릿이 `request.setAttribute` 후 forward, JSP는 JSTL·`<c:out>`
- 연결 정보·API 키는 `db.properties`·`api.properties` 등 저장소 밖 파일 — `.gitignore`에 넣고 `*.properties.example`만 올린다 (수업 코드는 코드에 직접 적지만 설정 파일로 빼기로 함, P008)
- 폴더: `src/main/java`(controller·service·dao·dto·api·util), `src/main/webapp/WEB-INF/views`(JSP), `db/`(번호 붙인 SQL)
- **결정 (P008)**: Q1 JSP는 `WEB-INF/views` 아래 / Q2 키·비밀번호는 `*.properties`로 빼고 `.gitignore` / Q3 그 밖의 기술은 수업과 같게
- 커밋 메시지는 한국어, 앞에 `[back]` `[view]` `[db]` `[docs]` 영역 표시. 사용자가 요청할 때만 커밋·푸시
- **수업에서 배운 범위**: 실습 폴더 `C:\Users\USER\eclipse-workspace` — HELLOJSP, Internal_Object(내장 객체), Actiontag, CafeMenu, Database(JDBC·bookdb), MyDiary(Maven·Servlet MVC·JSTL·로그인·jBCrypt), DreamTour(DAO·DTO·Controller, OMDb API + org.json). 강의자료 `Desktop\JSP\*.pdf`. 배우지 않은 기술을 쓰기 전에는 먼저 알리고, 배운 것만으로 하는 대안과 비교해 사용자가 고르게 한다. 새로 쓰게 된 개념은 `records/05_code-analysis.md` "새로 배운 개념" 표에 남긴다

## 주석 스타일 (P193~P195, 수업 실습 코드 `eclipse-workspace`의 말투를 따름)
코드를 새로 쓰거나 고칠 때 주석은 이 규칙대로 적는다. 2026-12-05에 `src/main`·`src/test`·JSP·`web.xml`의 기존 주석을 모두 이 규칙으로 바꿨다 (코드는 그대로, 주석을 뺀 코드를 HEAD와 대조해 확인).

- **`//`만 쓴다**: `/** */`·`/* */` 대신 `//` 줄 (수업 코드와 같음). 여러 줄이면 `//` 줄을 여러 개
- **명사형으로 끝낸다**: `// 일기 등록`, `// DB 접속 함수`, `// 예약 레코드 추가하기`처럼. "~한다." 같은 문장으로 끝내지 않는다
- **이유는 ` : ` 뒤에 붙인다**: `// 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성`. em dash(—)는 쓰지 않는다
- **클래스 위에는 역할 한 줄**: `// 영화 상세 + 흥행 추이 화면 : /movies/detail?code=12345678 (FR-07)`, `// watch_records 테이블 DAO : 연결은 서비스에서 받음`
- **서블릿 doGet·doPost 안에는 번호 단계**: `// 1. 주소의 code로 영화 상세 조회` → `// 2. JSP에서 쓸 수 있도록 request 객체에 저장` → … → `// 4. movie-detail.jsp로 포워딩`. DB 오류 catch에는 `// DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구`
- **문서 번호는 FR·BR·EX·NFR만** 괄호로 끝에 둔다 (요구사항 → 코드 → 테스트를 잇는 번호라 보고서·코드 캡처를 읽는 사람에게도 의미가 있음). P번호, 작업 코드(Z1·W2·X3·Q2 등), spec 파일 이름(03_movies 등), AC 번호, Eclipse 자동 생성 주석은 넣지 않는다 (대화 기록 안에서만 뜻이 있음)
- **줄 끝 주석**은 짧게: `response.sendError(404);  // 없는 영화 : 404 (EX-09)`
- **JSP**: 맨 위 `<%-- --%>`에 "화면 이름 (FR-xx) : ○○Servlet이 넘겨주는 값"과 값마다 한 줄(`box(BoxOfficePage) : DB를 읽었을 때만 / dbError : 못 읽었을 때만`). 안쪽 구역은 `<%-- 로그인 안 했을 때 --%>`처럼 짧은 이름표. `<script>` 안의 JS 주석도 같은 말투
- 주석은 코드가 **왜** 그런지와 **무엇을** 하는지를 적는다. 코드를 그대로 다시 읽어 주는 주석은 넣지 않는다
- 범위 밖: `db/*.sql`(SQL 주석은 그대로), `assets`의 JS·CSS
- **제출 직전 (P199 결정)**: 남은 작업을 다 끝낸 뒤 코드 주석의 (FR·BR·EX·NFR) 괄호를 저장소에서 일괄로 빼고(주석을 뺀 코드 대조 + 컴파일), 그다음 코드 캡처를 찍는다. 그 뒤로는 주석에 문서 번호를 넣지 않는다

## 진행 방식
사용자는 맡기지 않고 디테일하게 직접 진행하길 원한다.

1. **문서가 먼저, 단계마다 확정**: PRD → requirements → design·api-spec → 코드 → test-cases
2. **요청 단위로 하나씩**: `spec/` 파일의 "요청 단위 목록"을 보고 사용자가 직접 프롬프트로 하나씩 요청한다. AI는 요청받은 범위만 만든다. 여러 단위를 한 번에 진행하지 않는다 **(P103부터 — 마감이 가까워 사용자가 정함)** 기능 하나(spec 한 파일)를 한 묶음으로, 가이드와 계획을 한 번씩 낸다. 코드는 층 순서대로 만들고, 다 만든 뒤 층별로 설명하고, 예외는 실제로 일으킨다. 다른 기능까지 넘어가지는 않는다
3. **요청 프롬프트 가이드**: 요청 단위마다 AI가 먼저 가이드를 준다 — **내부 로직 설명** + **정할 것**(선택지마다 AI 추천 픽과 이유) + **이 단계에서 생길 수 있는 예외** + **프롬프트에 넣을 항목** + **예시 프롬프트**(사용자가 정할 부분은 `[선택지]` 빈칸). 작은 수정은 가이드 없이 바로
4. **계획 → 승인 → 적용**: 받은 프롬프트 범위만 계획(바꿀 파일, 예외 처리 표)을 먼저 보여 주고, 승인 뒤 적용한다. 요청이 애매하면 짜기 전에 먼저 묻는다
5. **화면은 샘플 먼저**: UI를 고칠 때는 코드를 바꾸기 전에 시안을 보여 주고 고르게 한다
6. **만든 뒤 확인**: 예외를 실제로 일으켜 확인하고, 사용자가 직접 써 보는 시간을 둔다
7. 기획·설계 결정은 사용자가 한다. 선택지와 근거를 제시하고 고르게 한다
8. 새 클래스(Servlet·Service·DAO·DTO)·테이블·JSP를 만들면 흐름과 그렇게 한 이유를 2~3줄로 설명한다 (보고서 "코드 구조 분석" 대비 — 과제 목적이 "코드 구조와 동작 원리 이해")

## JSP 백엔드에서 지킬 것
- **세로로 자른다**: 기능 하나를 `DB 표 → DTO·DAO → (외부 API 호출·파싱) → Service → Servlet → JSP` 순서로 끝까지 만든 뒤 다음 기능으로. 한 요청 단위는 그중 한 층
- **MVC**: JSP에는 스크립틀릿(`<% %>`) 대신 JSTL·EL. 화면에 넘길 값은 Servlet이 `request`에 담아 forward. JSP는 `WEB-INF/views` 아래에 두어 주소로 직접 못 열게
- **SQL은 PreparedStatement**: 사용자 입력을 문자열로 이어 붙이지 않는다. 연결·문장은 try-with-resources로 닫는다
- **한글**: 요청·응답·DB 연결·테이블 모두 UTF-8 (`utf8mb4`), 인코딩 필터
- **비밀 값은 저장소에 넣지 않는다**: Open API 인증키·DB 비밀번호는 저장소 밖 설정 파일. 문서·기록·프롬프트에도 적지 않는다
- **외부 API는 서버가 부른다**: 시간 제한, 실패하면 DB에 저장해 둔 값으로, 호출 횟수 제한(일일 트래픽) 확인
- **DB를 바꾸는 일은 스크립트로**: `db/001_init.sql`, `db/002_….sql`. 데이터를 지우거나 표를 없애는 작업은 실행 전에 사용자에게 확인

## 예외 처리 체크
요청 단위마다 `docs/exception-checklist.md`로 챙긴다 — 가이드에 예외를 넣고, 계획에 예외 처리 표(경우 → 화면·응답, EX 번호)를 넣고, 구현 뒤 **실제로 일으켜** 확인하고, 새 예외는 requirements EX·test-cases에 남긴다. **기능 하나(spec 한 파일)가 끝날 때마다 전체 코드를 다시 훑는다.**

## 기록 규칙
`[prompt-log]` 컨텍스트가 보이지 않으면 훅이 동작하지 않는 것이니 사용자에게 바로 알린다. `.claude/settings.json`의 훅 명령은 절대 경로라서 이 폴더를 옮기면 그 경로도 고쳐야 한다 (React 체험판 E01).

아래 일이 생기면 그 턴 안에 해당 파일에 짧게 추가하고, 관련 프롬프트 번호(P###)를 함께 적는다. 사용자가 "기록해줘"라고 할 때도 같다.

| 상황 | 파일 | 남길 것 |
|---|---|---|
| 아이디어·요구사항·설계 논의 | `records/01_planning.md` | AI 제안 요약, 사용자의 채택/제외/수정 결정과 이유 |
| 기능 구현 완료 | `records/02_dev-log.md` | 목표, 어떤 요청 단위였는지, 생성 결과 요약, 사용자가 고친 점 |
| 오류 발생·해결 | `records/03_errors-and-tests.md` | 오류 메시지 원문, AI 진단, 적용 결과, 진단이 맞았는지 |
| 기능 테스트·검증 | `records/03_errors-and-tests.md` 검증 표 | 무엇을 어떻게 확인했고 무엇을 발견했는지 |
| 품질 개선(UI/UX/구조) | `records/04_improvements.md` | 개선 전/후. UI라면 작업 전에 "개선 전" 캡처 먼저 |
| AI 코드에서 이상하거나 불필요한 부분 | `records/05_code-analysis.md` | 파일, 발견한 점, 조치 |
| 사용자가 장점·한계·느낀 점을 말함 | `records/07_reflection.md` | 사용자 말 그대로 + 맥락 |

- 사실만 적는다. 사용자의 판단 이유나 소감을 지어내지 않는다. 비어 있으면 물어본다
- 사용자가 이유 없이 "괜찮다·이대로"로 채택하면, 이유 칸 옆에 "**AI 코멘트**: 이렇게 했을 때의 장점"을 한두 줄 단다. 사용자의 이유인 것처럼 쓰지 않는다
- 하루 작업을 마칠 때 `02_dev-log.md`에 그날 요약과 작업 시간(prompt-log 시각 기준)을 남긴다. 이어서 작업할 때는 이 파일의 최근 항목으로 진행 상황을 파악한다
- **압축·새 세션 대비**: 일이 대화에만 있는 채로 턴을 마칠 때마다(계획을 보여 주고 승인을 기다릴 때, 단계 중간에 멈출 때) `02_dev-log.md` 맨 끝에 "**진행 중 — 이어서 할 때 여기부터**" 메모를 최신으로 둔다

## 보고서 작성 단계
양식이 나오면 `records/README.md` 매핑을 양식 목차에 맞게 고친다. 사용자가 보고서를 쓰자고 하면 매핑대로 모든 기록 파일과 `prompt-log.md`를 읽고, 항목별 초안과 빠진 재료 목록을 먼저 보여 준다.
