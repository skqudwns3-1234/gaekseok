# 객석 — 영화 박스오피스 분석 + 내 관람 기록

KOBIS(영화진흥위원회 영화관입장권 통합전산망) Open API로 박스오피스를 모아 보여 주고, 내가 본 영화를 기록하는 JSP 웹 서비스입니다. 웹서비스 개발 과제용이며 **로컬에서 비공개로만** 실행합니다 (아래 "약관" 참고).

- 기술: Maven · JSP · Servlet · JSTL · JDBC · MySQL · Bootstrap 5.3 · org.json
- 무엇을 만드는지: `PRD.md`, 설계: `docs/design.md`, 진행 기록: `records/02_dev-log.md`

## 필요한 것
| 항목 | 버전 (개발 PC 기준) |
|---|---|
| JDK | 17 이상 (`maven.compiler.release` 17) |
| Apache Tomcat | **11.x** — `jakarta.*` 패키지라 Tomcat 9 이하에서는 돌지 않음 |
| MySQL | 8.0, 포트 3306 |
| Eclipse | Enterprise Java and Web Developers (Maven 내장 m2e) |
| KOBIS Open API 키 | https://www.kobis.or.kr/kobisopenapi 에서 발급 |

## 처음 실행하기
1. **DB 만들기** — 이 폴더에서 한 번만 실행합니다. 이미 `boxoffice` DB가 있으면 첫 줄에서 멈춥니다(지우지 않음).
   ```
   mysql -u root -p --default-character-set=utf8mb4 -e "source db/001_init.sql"
   ```
2. **설정 파일 두 개 만들기** — `src/main/resources/` 에서
   - `db.properties.example` → `db.properties` 로 복사하고 `db.password` 에 본인 MySQL 비밀번호
   - `api.properties.example` → `api.properties` 로 복사하고 `kobis.key` 에 본인 키
   - 두 파일은 `.gitignore`에 들어 있어 Git에 올라가지 않습니다. 비밀번호·키를 다른 파일이나 채팅에 적지 마세요
3. **Eclipse로 가져오기** — File → Import → Maven → Existing Maven Projects → 이 폴더 선택
4. **Tomcat 11 서버에 올리기** — Servers 탭에서 Tomcat v11.0 서버에 `gaekseok` 프로젝트를 Add
5. **실행** — Project Explorer에서 **프로젝트 `gaekseok`** 를 오른쪽 클릭 → Run As → Run on Server
   - JSP 파일을 골라 실행하면 404가 납니다. JSP는 모두 `WEB-INF/views` 아래라 주소로 직접 열 수 없게 막혀 있기 때문입니다 (`records/03_errors-and-tests.md` E05)
6. 브라우저에서 **http://localhost:8080/gaekseok/** — 지금(0단계)은 DB 연결 확인 화면이 나옵니다

## 잘 안 될 때
| 현상 | 확인할 것 |
|---|---|
| 첫 화면에 "DB에 연결할 수 없습니다." | MySQL이 켜져 있는지, `db.properties`의 주소·비밀번호. 자세한 원인은 Eclipse **Console**의 `[홈] DB 상태 읽기 실패: [DB …]` 줄 |
| 새로 만든 Servlet·Filter 주소가 404 | Tomcat을 다시 시작 — 자동 다시 올림은 이미 읽은 클래스만 감시합니다 (E04) |
| 밖에서 고친 파일이 화면에 안 바뀜 | Eclipse에서 프로젝트 새로고침(F5) 또는 자동 새로고침 설정 (E03) |

## 약관 (KOBIS Open API)
- 모든 화면 바닥에 데이터 출처를 표시합니다.
- 이용약관 제6조 ②(결과 저장 금지)와 이 과제의 DB 저장이 겹치므로, **로컬 비공개 학습용으로만** 실행합니다. 배포·공개하기 전에 영화진흥위원회에 먼저 문의해야 합니다.

## 폴더
```
db/                       번호 붙인 SQL (001_init.sql), db/test/ 확인 스크립트
docs/                     요구사항 · 설계 · API 명세 · 테스트 케이스 · 예외 체크리스트
spec/                     요청 단위 설계서 (기능 하나에 파일 하나)
records/                  개발 기록 (보고서 재료)
src/main/java/com/boxoffice/
  controller/ dao/ dto/ filter/ util/
src/main/resources/       *.properties (Git 제외) + *.properties.example
src/main/webapp/
  assets/css/             gaekseok.css
  WEB-INF/web.xml         오류 화면 연결
  WEB-INF/views/          JSP (common/ 공통 머리·메뉴·바닥)
```
