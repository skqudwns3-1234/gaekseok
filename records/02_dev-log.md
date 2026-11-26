# 개발 일지

> 기능을 하나 끝낼 때마다, 그리고 하루를 마칠 때 남긴다. 이어서 작업할 때는 이 파일의 최근 항목부터 읽는다.

| 항목 | 내용 |
|---|---|
| 기간 | 2026-11-19 ~ 2026-12-05 (마감) |
| 총 소요 시간 | (prompt-log 시각 기준으로 마지막에 합산) |
| AI 도구 | Claude Code (데스크톱 앱) |
| 개발 환경 | Eclipse 4.40 (내장 Maven) · Java 17(release) / JDK 21 · Tomcat 11.0.25 · MySQL 8.0 · org.json · Bootstrap 5.3.3 |
| 저장소 | |
| 실행 방법 | |

## 기록
<!-- 형식: - **[요청 단위] 무엇을 (날짜, P번호)**: 목표 / 개발 방식(A 전체 생성 / B 단계별 / C 설계 중심) / 생성 결과 요약 / 사용자가 고친 점 / 확인한 것 -->

### 2026-11-19
- **폴더·기록 틀 만들기 (P001)**: React 과제의 진행 방식(문서 먼저 → 요청 단위 → 예외 확인 → 기록)과 "기말 시작 세트"를 JSP 백엔드 과제에 맞게 옮김. 프롬프트 자동 기록 훅 설치. 보고서 양식이 아직 없어 React 보고서 목차로 임시 매핑(`records/README.md`)

- **아이디어 회의 (P002–P003)**: 기말과 별개 주제, 초기 아이디어 없음 → AI 후보 6개 중 A 영화(KOBIS) 채택. 교수님 안내("편의성 추가")에 맞춰 차별점 후보 9개 제시

### 2026-11-23
- **차별점 확정 (P004)**: AI 추천 조합 그대로 채택 — ⑧ 상영 종료 임박 경고 + ①② 개봉 N일차 비교·관객 돌파 기록 + ④ 내 취향 리포트. 사용자 요청으로 이유 없이 채택한 항목에 "AI 코멘트"(장점) 작성 (`01_planning.md` §2④)

- **자기평가 보류 (P005–P006)**: 백엔드 과제 양식에 없을 수도 있어 양식이 나오면 그때 채우기로 함

- **개발 환경 확인 (P007)**: AI가 PC를 살펴 수업 실습(eclipse-workspace의 MyDiary·DreamTour)과 같은 구성을 기준으로 정리 — Eclipse 4.40 + 내장 Maven, Tomcat 11(jakarta), Java 17, MySQL 3306, HttpURLConnection + org.json, Bootstrap 5.3.3 (`CLAUDE.md` 기술과 폴더). 수업 방식과 다르게 할지 정할 것 Q1~Q3를 `01_planning.md` §2⑤에 둠

- **환경 결정 (P008)**: Q1~Q3 추천대로 — JSP는 `WEB-INF/views`, 키·비밀번호는 `*.properties`, 그 밖은 수업과 같게. `design.md` 1절 기술 구성 표 채움

- **PRD v0.1 초안 (P009)**: 키 발급보다 PRD를 먼저 쓰기로 함(사용자). AI 초안 — 기능 F01~F17, 화면 11개, 일정 재조정, 확인 필요 Q4~Q10. 디자인 도구(Claude Design) 질문에 AI 의견 기록(`01_planning.md` §2②)

- **디자인 요청서 (P010–P011)**: Claude Design으로 틀을 잡고 AI가 Bootstrap으로 옮기는 절차 정함(`design.md` 9.5). Claude Design에 보낼 `docs/design-brief.md` v0.1 작성

- **PRD v0.2 (P018)**: Q5·Q6·Q7·Q9 모두 AI 추천대로 결정, 이유 없이 채택해 `01_planning.md`에 AI 코멘트. Chart.js를 새 개념으로 기록

- **KOBIS 약관 확인 (P021–P022)**: 키는 오픈API 사이트의 별도 회원가입으로 받음(본 사이트의 영화사·상영관·영화인 회원은 해당 없음 — P022에서 AI가 질문을 잘못 짚은 것 정정). 가입 동의 3개 중 필수 2개만 동의하면 됨. 약관 제6조 ②(결과 저장 금지)가 과제의 DB 저장 요건과 부딪힘 → PRD 12절 위험·Q11로 올림, 사용자 결정 대기

- **KOBIS 키 발급·첫 호출 (P023–P024)**: 키 신청 문구 안내, 키를 예시 파일에서 `api.properties`로 옮김. 실제 응답으로 `api-spec.md` v0.2 A절 작성 — 10위 고정, 오늘은 빈 목록, 오류도 HTTP 200, 재개봉작 문제 발견

- **약관 결정 (P025)**: Q11 — 로컬 비공개 학습용으로 진행, 배포할 일이 생기면 KOFIC에 문의. PRD v0.3

- **requirements v0.1 초안 (P026)**: PRD 문제 정의·이름보다 requirements를 먼저 쓰기로 함(사용자). FR 19·NFR 11·BR 17·EX 25·AC·RQ 10. KOBIS 실제 응답에서 찾은 재개봉작·10위 제한·오류 모양을 BR·EX에 반영

- **requirements v0.2 (P027)**: RQ1~RQ10 결정 — RQ9만 사용자가 수정(평점 1.0~5.0, 소수 첫째 자리), 나머지 AI 추천대로. `design-brief.md` 평점 표기도 맞춤

- **requirements v1.0 확정 (P028)**: v0.2 내용 그대로 확정. BR-08(상영 종료 기준)만 설계에서 데이터를 보고 정함

- **DB 설계 가이드 → 재검토 2번 (P029–P031)**: AI 가이드 1차(D1~D8) → 사용자가 "연결·의존 다시 꼼꼼히"(P030) → D9~D12·빈칸 3개 → 사용자가 "더 다양한 경우의 수"(P031) → KOBIS를 실제로 약 390번 불러(830줄·297편) `docs/db-design-review.md` 작성: 실측 K1~K28, requirements 빈칸 R1~R10, DB 결정 D1~D16. 큰 발견: 매출액 최대 96.9억(INT 초과), 수집 첫날 돌파 기록 오류, KOBIS 값의 공백, 없는 영화 코드는 null 응답

- **DB 설계 초안 (P032)**: R1~R10·D1~D16 모두 추천대로 채택 → requirements **v1.1**(RQ11~RQ20, BR-18, EX-26~29, AC 5개), design.md **0.2**(4절 ERD·연결 표, 5절 표 9개 정의, 6절 스키마 규칙, 13절 결정·확인 필요, 14절 추적), api-spec **0.3**(A1 DB 칸, C절 이름 대응표). 수업 실습 코드에 없던 개념 5개(트랜잭션·FK·복합 PK·CHECK·ON DUPLICATE KEY)를 design.md DQ1·`05_code-analysis.md`에 올리고 확인 요청

- **DQ1 결정 + 개념 정리 (P033–P034)**: 수업 밖 DB 개념 5개를 쓰기로 함. 사용자 요청으로 "꼭 알아야 할 핵심"을 `05_code-analysis.md` 5.1에 정리 — 트랜잭션은 같은 Connection이어야 묶임(서비스가 연결을 DAO에 넘기는 구조), FK는 부모 먼저, 복합 PK 칸 순서 = 인덱스 순서, CHECK는 서버 검사의 대신이 아님, ON DUPLICATE KEY는 반환값으로 새 줄 구분 불가

- **DB 설계 확정 + 레퍼런스 찾을 곳 (P035)**: design.md A절을 0.2 내용 그대로 확정 → **0.3**. 사용자가 디자인 레퍼런스를 찾기 어렵다고 해서 AI가 영역별 사이트·볼 부분·주의를 `docs/design-rationale.md` **1.1** 2.0에 정리, 캡처 폴더 `records/screenshots/ref/` 만듦. 사용자가 보고 골라 건네주기로 함

- **화면 시안 2차 (P037)**: 사용자가 레퍼런스 3개(씨네21·KMDb·부산영상위원회 캡처)를 줌 → `records/screenshots/ref/R01~R03`에 저장, `design-rationale.md` 1.2에 등록·준거로 거름(점수 7·5·6, R03은 숫자 표시만). 캔버스에 2차 시안 3장(홈·영화 상세 1280px, 홈 모바일 390px)을 1차 아래 줄에 추가 — 1차는 그대로 둠. 요소 17개의 결정·이유·근거를 3절에 채움(✓는 사용자 검토 뒤)

### 2026-11-24
- **기말과 합칠지 논의 (P038–P039)**: 사용자가 기말 연구실 웹사이트와 묶어 프로토타입처럼 진행하는 방안을 물음 → AI 의견(주제 유지 + 공통 뼈대만 연결) → 합치지 않고 KOBIS 그대로 진행하기로 함

- **[0-1 DB 스키마] `db/001_init.sql` (P042–P046)**: 목표 — 확정한 DB 설계(design.md 5~6절)를 실행 가능한 SQL로. 개발 방식 B(단계별: 가이드 → 사용자 프롬프트 → 계획 → 승인 → 작성). 사용자 결정: 표 9개 한 번에·그냥 CREATE·제약 이름 직접·`--` 주석+표 COMMENT·확인 스크립트 따로(ROLLBACK)·실행은 AI가 터미널을 띄우고 사용자가 비밀번호 입력·spec 등록. 사용자가 고친 점: 계획 승인 때 "예외 확인 더 잘 해서" → 확인 20개 → 60여 개. 결과: 표 9·FK 8·CHECK 14 생성, 두 번 실행 시 1007로 멈춤, 확인 스크립트 기대한 오류 38개와 성공 케이스 모두 일치(DT-01~17). 오류 E01(`-e source`에서 `--force` 안 먹음 → `.cmd`로 해결), E02(`.cmd` 한글 주석 경고 → ASCII로, 재확인 전). 서버가 막아야 할 것 5가지 발견 → `exception-checklist.md` 4절. spec `00_overview`(순서 표)·`00_setup`(0-1 완료) 초안 — 사용자 확정 전

- **디자인 AI 티 점검 (P048)**: 2차 시안이 "AI 티 난다"는 지적에 원인 6가지를 코드로 확인해 `05_code-analysis.md` 4절에 기록. 고칠 방향은 사용자가 고르는 중 → 사용자가 "제안대로 홈 먼저"(P049): 캔버스에 `Home3`(3차 · 홈) 추가, 요소 11개 근거를 `design-rationale.md` v1.3에. 사용자가 보고 괜찮으면 상세·모바일로 넓힐 예정 → 사용자가 "주황이 클로드 같다"(P050) → 경고색(지금·A 검정 라벨·B 보라·C 빨강)·글꼴(지금 Noto+Oswald·A Pretendard·B Noto) 비교 보드 `Compare3-ColorFont`를 캔버스에 추가(P051, Pretendard v1.3.9 woff2 3개를 사용자 허락 받고 받아 캔버스 자산으로 올림). 사용자가 고르면 Home3에 반영 → A + A 선택(P052): Home3에 검정 라벨·Pretendard·`#111111` 반영. 다음: 사용자가 Home3 최종 확인 → 상세·모바일 3차로 넓히기. (P053) 사용자: 내림 파랑은 좋은데 오름 빨강 `#CC2A2A`가 마음에 안 듦 → 비교 보드 3절에 오름 색 5안(지금 / A 크림슨 `#D1243A` / B 선명한 빨강 `#E01E1E` / C 진한 빨강 `#B3001B` / D 장밋빛 `#E0284F`) 추가 → A 크림슨 `#D1243A` 선택(P054), Home3에 반영. (P055) 상세·모바일 3차 추가: `MovieDetail3`([차트]/[표] 탭이 눌러서 바뀜 — 남아 있던 [표] 탭 시안 채움), `HomeMobile3`. 근거 9개 `design-rationale.md` v1.6. 다음: 사용자가 3차 확인 → 남은 시안(흥행 비교·취향 리포트 3차, 빈 상태 3개, 서비스 이름 Q4). (P056) 사용자 "비교·리포트 그려 줘" → `Compare3`(세로축 탭 누적/그날/순위가 눌러서 바뀌고 N일차 표도 같이 바뀜, 세 영화는 보라 실선·검정 실선·회색 점선, 10위 밖이던 날은 선을 끊음, 빈 칸은 "아직"/"10위 밖")·`Report3`(어두운 띠 숫자 4개, 장르 나 vs 대중을 표 하나로, 0.5편 규칙·미상 줄, 감독은 2편 이상만) 추가. 근거 11개 `design-rationale.md` v1.7. 그리다 발견: Home3 돌파 소식의 "450만 돌파"는 BR-09 기준(100·200·300·500·700·1000만)에 없음, "북쪽 바다의 등대 300만 · 11.21 · 24일차"는 TOP 10 표 숫자(11.22 누적 3,021,447, 그날 32,118)로 계산하면 11.22·25일차 — 고칠지 사용자에게 물음 → (P058) "숫자 수정 가자": Home3·HomeMobile3 돌파 소식을 한강의 밤 200만 · 11.22 / 북쪽 바다의 등대 300만 · 11.22 · 25일차 / 어느 여름날…: 감독판 100만 · 11.15 · 11일차로 고침(`05_code-analysis.md` 4절). (P059) 빈 상태 3개를 캔버스 4줄째에 추가: `HomeGuest3`(로그인 안 함 — 경고 자리에 안내·예시·로그인 버튼, TOP 10 종료 임박 라벨 뺌), `CompareEmpty3`(고르기 전 — 1·2·3 칸, 예시 묶음 3줄), `ReportEmpty3`(기록 부족 — 3 / 5편 진행 막대, 센 영화 표로 N차 관람 설명, 찜에서 바로 기록). 근거 3개 `design-rationale.md` v1.9. (P060–P062) 서비스 이름: 1차 후보 4개 → 사용자 "별로, 다른 라인업" → 2차 6개 → 객석·막간 로고 비교 보드 `Name3` 추가(4줄째) → (P063) **객석**으로 결정: 3차 시안 8장의 글자 로고를 객석으로(A 이름만, 1·2차는 기록으로 그대로), PRD v0.4 Q4·제목, requirements·design·api-spec·test-cases 제목, design-brief 반영. (P064) CLAUDE.md 제목도 객석으로. 사용자가 "이제 코드로?" → 0-2 Maven 틀 전에 spec `00_overview`·`00_setup` 초안 확정 필요, 일정이 PRD 13절보다 밀림(11/25에 0-2 전). (P065) 사용자 요청으로 코드 단계를 새 세션 "객석 코드 단계 — 0-2 Maven 틀부터"(local_b155d3e3)로 넘김 — 지금까지 진행 상황(문서 버전·0-1 완료·시안 3차·디자인 규칙·일정 지연)과 다음 순서(spec 00 확정 → 0-2 가이드)를 담은 인수인계 프롬프트를 보냄. 이 디자인 세션은 여기서 마무리

### 2026-11-25
- **코드 단계 세션 시작 (P066)**: 디자인 세션에서 넘겨받음. 진행 상황 보고, spec `00_overview`·`00_setup` 확정 질문, **0-2 Maven 틀 가이드** 제공(내부 로직·정할 것 G1~G7과 추천·예외·프롬프트 항목·예시 프롬프트). 확인한 것: MyDiary pom(servlet 6.1.0·jsp 4.0.0·JSTL api 3.0.2 + glassfish 3.0.1·mysql 9.3.0·jbcrypt 0.4, web.xml 없음), DreamTour는 org.json을 `json-20250517.jar`로 WEB-INF/lib에 직접 넣음(Maven 아님), 이 폴더는 OneDrive 아래 + Git 저장소 아님 + `src`에는 `api.properties`(.example)만 있음

### 2026-11-26
- **[0-2 Maven 틀] (P068–P069)**: 목표 — Eclipse에서 Tomcat 11로 도는 Maven 웹 프로젝트의 틀. 개발 방식 B(가이드 P066 → 사용자 프롬프트 P068 → 계획·예외 표 X1~X10 → 승인 P069 → 적용). 사용자 결정은 G1~G7 모두 추천안(`01_planning.md` §2⑥). 생성: `pom.xml`(com.boxoffice:gaekseok, war, MyDiary 의존성 + org.json 20250517), 폴더 `src/main/java/com/boxoffice/`·`src/main/webapp/WEB-INF/views/`, 임시 `src/main/webapp/index.jsp`(`<c:out>` 한글·serverInfo·contextPath), `src/main/resources/db.properties.example`(키 `db.url`·`db.user`·`db.password`), `.gitignore`에 `bin/`·`.claude/settings.local.json` 추가, `git init -b main`(커밋은 안 함). 비밀 값 확인: check-ignore로 제외 규칙 4개 동작, 올라갈 파일 37개에 키 파일 없음·KOBIS 키 값 없음·비밀번호 줄 없음. 사용자가 고친 점: 없음. → (P070) 사용자 Import·실행 확인, AI도 브라우저로 확인. (P071) X7: 인코딩 선언을 지웠는데 화면이 안 바뀜 → Eclipse가 바깥 변경을 모름(E03) → 사용자가 자동 새로고침 설정을 켬 → 깨짐 확인(응답 헤더는 UTF-8 그대로 — 원인은 `pageEncoding`, `05_code-analysis.md` 5절) → 되돌려 정상. **0-2 완료**. (P072) 사용자 요청으로 **첫 커밋 `0a501a3`** `[back] 0-2 Maven 틀 + 지금까지 문서·기록` — 파일 38개, 커밋 직전 비밀 파일·KOBIS 키 값·메일 주소 다시 확인(없음), 커밋 뒤 `git ls-files`에도 `*.properties`·`settings.local.json` 없음. CRLF 경고(X9)는 예상대로 뜸, 동작 영향 없음

- **[0-3 DBUtil] (P073–P076)**: 목표 — `db.properties`로 MySQL에 연결하는 util 층. 개발 방식 B(가이드 P073 → 프롬프트 P074 → 계획 → 승인 P075 → 적용). 사용자 결정: 처음 한 번 읽기, SQLException + 원인 구분, UTF-8 + trim, connectTimeout 5초, 확인 클래스, `db.properties`는 AI가 틀·사용자가 비밀번호(P074), Y4는 MySQL을 끄지 않고 응답 없는 주소로 흉내·DBUtilCheck 남김(P075). 생성: `util/DBUtil.java`(머리말 7가지로 오류 구분, static 블록에서 예외 대신 원인 기억), `src/test/java/.../DBUtilCheck.java`, `db.properties`(Git 제외), `.example`·design.md 0.4에 connectTimeout. 적용 중 AI가 더한 것: BOM 떼기(Y13). 확인: 진짜 설정은 건드리지 않고 임시 설정 폴더로 Y1~Y7·BOM·빈 비밀번호 → 모두 기대대로, Y4 5,227ms, 정상 "모두 통과", 출력에 비밀번호 없음 → test-cases 0.3 UT-01~10. 사용자가 고친 점: 없음

- **[0-4 인코딩 필터 + 공통 레이아웃] (P079–P084)**: 목표 — 모든 화면이 같이 쓰는 머리·바닥과 한글 처리. 개발 방식 B(가이드 P079 → 질문 P080 "부트스트랩 쓰는 거 아님?" → 프롬프트 P081 → 계획·예외 표 Z1~Z12 → 승인 P082 → 적용). 사용자 결정: 인코딩 필터, `<jsp:include>`+`<jsp:param>` 조각 3개(header·navbar·footer), `gaekseok.css` 한 파일 + Pretendard dynamic-subset, 메뉴 주소는 00_overview 임시, 로그인 두 갈래 `c:choose` + 세션 이름 `loginMember`, 출처 문구 + KOBIS 링크 + 과제 안내, 확인은 임시 index.jsp 미리보기 + 한글 POST 폼 + 서버 설정 잠깐 막기. 사용자가 고친 점: 출처 문구 띄어쓰기는 프롬프트 대신 계획대로("영화관입장권 통합전산망 오픈API"), 로그인 메뉴는 `loginMember`로 바로(P082). 생성: `filter/EncodingFilter.java`, `WEB-INF/views/common/{header,navbar,footer}.jsp`, `assets/css/gaekseok.css`, index.jsp를 미리보기 + POST·GET 폼으로. 확인: a(설정 그대로) Z3~Z10 통과·캡처 3장 → b(서버 UTF-8 막음 + 필터) 정상 → c(필터도 끔) POST만 깨짐, GET 정상 → 되돌림(서버 설정 해시 원본과 같음) → d 정상 → test-cases 0.4 LT-01~10, design.md 0.5(9절·11절). 오류 E04(꺼 둔 필터를 다시 켜면 자동 다시 올림 안 됨 → 재시작). 사용자가 브라우저에서 직접 써 봄 → "써 봄, 괜찮음"(P085), 고친 점 없음. **0-4 완료**

<!-- 맨 끝에는 늘 아래 메모를 최신으로 둔다 -->
- **진행 중 — 이어서 할 때 여기부터 (P073)**: **0-2 완료, 첫 커밋 `0a501a3`**(그 뒤 기록 수정과 prompt-log는 아직 커밋 안 됨 — 다음 커밋에 같이). **0-3 DBUtil 완료 (P076)** — UT-01~10 통과, 기록 다 남김. 사용자 Eclipse 실행도 "모두 통과"(P077). **커밋 `5a182cd` (P078)** `[back] 0-3 DBUtil — …` 파일 10개, 직전 비밀 파일·KOBIS 키·DB 비밀번호 줄 검사 없음, 커밋 뒤 `*.properties` 추적 안 됨. **0-4 적용 중 (P082 승인: 출처 띄어쓰기는 계획대로, loginMember)**: 파일 다 만듦, a단계·Z3~Z10 확인 끝(캡처 `records/screenshots/0-4_*`). **(P083) b·c 끝**: b(서버 UTF-8 막음 + 필터 켬) POST·GET 한글 같음, 요청 인코딩 UTF-8 / c(필터까지 끔) POST `ê°ì ð¬ íê¸ íì¸` 깨짐·인코딩 "(정해지지 않음)", GET은 정상(Tomcat 커넥터 URIEncoding 기본 UTF-8). **되돌림 완료**: `@WebFilter("/*")` 복구, 서버 `web.xml` 백업으로 복구(SHA256 DDA7FA96… 일치). 단, 필터를 다시 켠 변경은 자동 다시 올림이 안 됨(꺼 둔 동안 필터 클래스가 한 번도 로드되지 않아 Tomcat이 바뀐 것을 감시하지 않음 → 05·03에 남길 것). **(P084) 0-4 완료** — d 정상, 기록 다 남김(design 0.5, 00_setup 0-4 ✅, 03 E04·검증 2줄, 05 파일 3줄·개념 2줄, test-cases 0.4 LT-01~10). 사용자 직접 써 봄 "괜찮음"(P085). **지금: 커밋 여부 또는 0-5 가이드 요청 대기**. 커밋은 사용자 요청 시(0-3 커밋 뒤 바뀐 것: dev-log·prompt-log·0-4 파일·문서 전부). 그다음 0-5 가이드("DB 한 줄 → Servlet → JSP"). **(P081 프롬프트)** — (P080 사용자 질문 "부트스트랩 쓰는 거 아님?" → Bootstrap이 뼈대, `gaekseok.css`는 Bootstrap 5.3 CSS 변수만 덮어씀을 설명). J1~J8 모두 추천안, J6은 "두 갈래 지금 + loginMember"로 해석해 계획에 적음. **지금: 0-4 계획 승인 대기** — 파일: `filter/EncodingFilter.java`, `WEB-INF/views/common/{header,navbar,footer}.jsp`, `assets/css/gaekseok.css`, index.jsp(미리보기 + POST 폼). 확인 4단계(a 지금 / b 서버 UTF-8 막음 / c + 필터 끔 → 깨짐 / d 되돌림, 서버 설정은 백업 후 사용자가 Tomcat 재시작). 예외 Z1~Z12. 승인 때 받을 것: 출처 문구 띄어쓰기, 일부러 일으킬 예외 범위. 이전 메모(P079 가이드): 가이드 결정 J1~J8: J1 인코딩 필터(★, 수업 밖 — 실습 코드엔 서블릿마다 setCharacterEncoding), J2 `<jsp:include>`+`jsp:param`(★ 수업 Actiontag), J3 조각 3개 header·navbar·footer(★), J4 `assets/css/gaekseok.css`에서 Bootstrap 변수 덮어쓰기 + Pretendard dynamic-subset CDN(★), J5 메뉴 주소는 00_overview 주소 임시(★, 검색 파라미터 `q`), J6 로그인 두 갈래 `c:choose` + 세션 이름 `loginMember`(★), J7 출처 문구에 "오픈API" 넣고 KOBIS 링크(★ — 시안 문구엔 "오픈API" 없음, FR-19엔 있음), J8 확인: index.jsp를 레이아웃 미리보기 + 한글 POST 폼, Eclipse `Servers/…-config/web.xml` 31·32줄 UTF-8을 잠깐 막아 필터 있음/없음 비교(★). 시안 대응표는 Home3·HomeMobile3 머리·바닥 기준. 수업 MyDiary footer.jsp가 `<!DOCTYPE><html>`을 또 열어 html이 겹침 → 05에 남길 것. **다음** → **0-4 인코딩 필터 + 공통 header·navbar·footer 가이드** (Tomcat 11 conf/web.xml이 이미 UTF-8인데 필터를 두는 이유, 화면이라 시안 → Bootstrap 대응표 먼저, 출처 문구 FR-19). H1 처음 한 번·H2 SQLException + 원인 문장(에러 구분)·H3 UTF-8 + trim·H4 5초·H5 확인 클래스·H6 AI가 `db.properties` 틀(비밀번호 칸 비움) → 사용자가 비밀번호만. **지금: 0-3 계획 승인 대기** — 파일: `util/DBUtil.java`, `src/test/java/.../DBUtilCheck.java`, `db.properties`(비밀번호 빈 칸), `.example`·design.md 6절에 connectTimeout(0.3→0.4). 예외 표 Y1~Y12, 오류 구분 6가지 머리말. 남은 질문 2개: Y4를 닿지 않는 주소로 흉내(★) / MySQL 끄기, 확인 클래스 남김(★) / 지움. (이전 P073 가이드) 가이드 결정: H1 설정 읽는 시점(★ 처음 한 번), H2 실패를 알리는 방법(★ SQLException + 원인 문장, 수업 DreamTour의 null 반환은 NPE로 원인이 가려짐), H3 Properties 읽기(★ UTF-8 Reader + 값 trim), H4 URL에 connectTimeout(★ 5초), H5 확인 방법(★ `src/test/java` main 클래스, AI가 명령줄로도 돌림), H6 `db.properties`는 사용자가 직접 만들고 비밀번호 입력. 예외 Y1~Y12. 0-3 주의: `Properties.load(InputStream)`은 ISO-8859-1로 읽음(값에 한글 없음 — UTF-8 Reader로 읽을지 가이드에서 설명), `db.properties`가 없을 때·비밀번호 틀릴 때·MySQL 꺼짐 예외. 0-4 주의: Tomcat 11 `conf/web.xml`이 요청·응답 UTF-8을 이미 기본으로 둠 → 인코딩 필터가 필요한 이유(서버 설정에 기대지 않기)를 가이드에서 설명. spec 00 초안 확정(일정 열·문서 줄)은 아직 답 없음. (이전 P069 메모) X7(index.jsp 인코딩 선언 잠깐 지워 한글 깨짐 확인) → `00_setup` 0-2 ✅ → 첫 커밋 여부(사용자 요청 시) → 0-3 DBUtil 가이드. 0-3 주의: `Properties.load(InputStream)`은 ISO-8859-1로 읽음 → 값에 한글이 없어 문제없지만 UTF-8 Reader로 읽을지 가이드에서 설명. spec 00 초안 확정(일정 열·문서 줄)은 아직 답 없음. 아래는 P066 메모
- **(이전) P066**: 코드 단계 세션(local_b155d3e3). 0-1 DB 스키마 완료(P046), 화면 시안 3차 완료(P063, 캔버스 https://claude.ai/artifact/ETTXyu32BCzDe9HUGTNYWz, 3절 ✓ 체크는 사용자 검토 대기 — 코드와 같이 진행). **0-2 프롬프트 받음 (P068)**: 패키지 `com.boxoffice`, 프로젝트 `gaekseok`, 지금 폴더에 AI가 작성 → 사용자 Import, MyDiary 버전 + org.json 20250517, web.xml 없음, Git 로컬만(첫 커밋 전 비밀 값 확인), db.properties.example 3306·boxoffice·root, 임시 index.jsp. **지금: 0-2 계획 승인 대기** (파일 6개 + git init, 예외 표 X1~X10). 아직 답 없는 것: spec `00_overview`·`00_setup` 초안 확정(일정 열, 문서 줄 추가). 승인 받으면 적용 → 사용자가 Eclipse에서 Import → Tomcat 11 실행 확인 → `spec/00_setup.md` 갱신. 그다음 0-3 DBUtil → 0-4 → 0-5 → 0-6 → api-spec B절·design B절 → 1 수집. 남은 것: BR-08(7번 기능에서), E02(`.cmd` 경고 — 다음에 그 파일 쓸 때), PRD 2절(사용자), KOBIS 하루 호출 제한 숫자 확인
