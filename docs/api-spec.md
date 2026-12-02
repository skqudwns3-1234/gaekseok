# 객석 API 명세

> 버전 0.20 (A절 실제 응답 P024 · C절 이름 대응표 P032) · 코드보다 먼저 정하고 확정한다. 바꿔야 하면 이 문서를 먼저 고치고(버전·변경 기록) 코드에 반영한다.
> A절은 **우리가 부르는 외부 Open API**, B절은 **우리가 만드는 서블릿 주소**다.
> **인증키 값은 여기에 적지 않는다** — 설정 파일 이름만 적는다.

# A. 외부 Open API

> 2026-11-23 키 발급 뒤 실제로 한 번씩 불러 확인함 (P024). 응답 원본은 저장소에 두지 않는다.
> ⚠️ KOBIS 이용약관 제6조 ② "결과를 복제 또는 저장할 수 없다" — DB 저장 요건과 충돌. **PRD Q11 결정(P025)**: 로컬 비공개 학습용으로 진행, 배포할 일이 생기면 먼저 KOFIC에 문의. 화면에 출처("영화진흥위원회 통합전산망 오픈API") 표시 — 약관 제3조·제6조 ⑤

## A0. 공통
| 항목 | 내용 |
|---|---|
| 제공처 · 문서 | 영화진흥위원회 영화관입장권통합전산망 오픈API — kobis.or.kr/kobisopenapi |
| 기본 주소 | `https://www.kobis.or.kr/kobisopenapi/webservice/rest` — 문서는 `http`지만 `https`도 같은 응답(2026-11-30 실측, JDK 21: 둘 다 200·10건·3,596자). 키가 암호화돼 가도록 `https`를 씀 (C6, P104) |
| 인증 | 쿼리 `key` — `api.properties`의 `kobis.key` (32자) |
| 응답 형식 | 주소 끝을 `.json`으로 하면 JSON |
| **값 타입** | 숫자도 전부 **문자열**로 옴 (`"audiCnt":"111489"`) → 파싱할 때 `Integer.parseInt`·`Long.parseLong` (매출 누적은 int를 넘을 수 있어 long) |
| **오류 모양** | 키가 틀려도 **HTTP 200** + `{"faultInfo":{"message":"…","errorCode":"320010"}}` → 상태 코드만 보고 성공 처리하면 안 됨. `faultInfo`가 있는지 먼저 확인 |
| 호출 제한 | **하루 3,000회** (사용자가 알려 줌, P104 — 넘었을 때의 응답은 아직 모름) |

## A1. 일별 박스오피스
| 항목 | 내용 |
|---|---|
| 요청 | `GET {기본}/boxoffice/searchDailyBoxOfficeList.json?key=…&targetDt=YYYYMMDD` |
| 결과 수 | **항상 최대 10위** — `itemPerPage=20`을 줘도 10건 (확인함) |
| 오늘 날짜 | 2026-11-23에 `targetDt=20261123` → HTTP 200, `dailyBoxOfficeList: []` (빈 목록). **어제까지만 있음** |
| **값이 바뀌는 시간** | 전날 자료는 다음 날 오전까지 계속 바뀌고 마감 뒤에도 보정될 수 있음 (KOBIS 일별 박스오피스 화면 안내, 2026-11-30 확인). 실측: 11-22 1위 관객이 11-23 오전 11시쯤 111,489 → 11-30에 111,500 (E09) |

**요청 파라미터**
| 이름 | 필수 | 예시 | 설명 |
|---|---|---|---|
| key | 예 | (설정 파일) | 발급 키 |
| targetDt | 예 | `20261122` | 조회 날짜, `YYYYMMDD` (하이픈 없음) |
| itemPerPage | 아니오 | — | 10 넘게 줘도 10건 |
| multiMovieYn, repNationCd, wideAreaCd | 아니오 | — | 다양성 영화·한국/외국·지역 구분 (이번엔 안 씀) |

**응답 예시** (2026-11-22, 1위만)
```json
{"boxOfficeResult":{"boxofficeType":"일별 박스오피스","showRange":"20261122~20261122",
 "dailyBoxOfficeList":[{"rnum":"1","rank":"1","rankInten":"0","rankOldAndNew":"OLD",
  "movieCd":"20247221","movieNm":"폭설","openDt":"2026-11-18",
  "salesAmt":"1129518510","salesShare":"39.5","salesInten":"-203163870","salesChange":"-15.2","salesAcc":"4225940180",
  "audiCnt":"111489","audiInten":"-19279","audiChange":"-14.7","audiAcc":"423196",
  "scrnCnt":"1244","showCnt":"4641"}]}}
```

**필드 → 쓰는 곳**
| JSON 필드 | 뜻 | 쓰는 기능 | DB 칸 (design.md 5.5, P032) |
|---|---|---|---|
| rank | 순위 | F03, F06, F13 | `daily_box_offices.rank_no` |
| rankInten | 전날 대비 순위 변동 (+ 상승 / − 하락) | F14 역주행 | `rank_inten` |
| rankOldAndNew | `NEW` 전날 순위에 없던 영화 / `OLD` — "처음 나옴"이 아님. 실측 213일의 NEW 145번 중 27번은 전에도 10위 안에 있었고(전날 10위 안은 0번), 17편은 두 번 이상 NEW (P114) | F14 NEW 배지 | `rank_old_and_new` |
| movieCd | 영화 코드 (영화 상세 조회 키) | 전부 — 영화 표와 연결 | `movie_cd` (FK → `movies`) |
| movieNm | 제목 | 화면 | `movies.movie_nm` (기본 줄을 만들 때만) |
| openDt | 개봉일 `YYYY-MM-DD` | F06 개봉 N일차 | `movies.open_dt` (기본 줄을 만들 때만) |
| audiCnt / audiAcc | 그날 관객 / 누적 관객 | F05, F06, F07 돌파 기록 | `audi_cnt` / `audi_acc` |
| audiInten, audiChange | 전날 대비 관객 증감 수 / 증감률(%) | F11 보조 | `audi_inten` / `audi_change` |
| scrnCnt / showCnt | 스크린 수 / 상영 횟수 | **F11 상영 종료 임박** | `scrn_cnt` / `show_cnt` |
| salesAmt, salesShare, salesAcc | 매출액·점유율·누적 매출 | (선택) 통계 | `sales_amt` / `sales_share` / `sales_acc` |
| rnum, salesInten, salesChange | 줄 번호, 매출 증감 | — | 저장 안 함 (D2·D7) |

**결과 코드·오류**
| 경우 | API가 주는 것 | 우리 처리 | EX |
|---|---|---|---|
| 정상 | HTTP 200 + `boxOfficeResult` | 저장·표시 | |
| 키 오류 | HTTP 200 + `faultInfo` (errorCode 320010) | 수집 실패 안내, 로그에 errorCode (키는 남기지 않음) | |
| 오늘·미래 날짜 | HTTP 200 + 빈 목록 | 기본 날짜를 "어제"로, 빈 목록은 "아직 집계 전" 안내 | |
| 호출 제한 초과 (하루 3,000회) | 실제 응답은 아직 모름 | 키 오류가 아닌 `faultInfo`는 모두 "수집을 멈춤"으로 처리 (P105) | EX-03 |
| 시간 초과·네트워크 | — | 연결·읽기 timeout, 저장해 둔 데이터로 화면 | |

## A2. 영화 상세정보
| 항목 | 내용 |
|---|---|
| 요청 | `GET {기본}/movie/searchMovieInfo.json?key=…&movieCd=20247221` |
| 응답 루트 | `movieInfoResult.movieInfo` |

**쓰는 필드**
| JSON 경로 | 예시 | 쓰는 기능 |
|---|---|---|
| movieNm / movieNmEn | 폭설 / White Blast | 화면, (나중) OMDb 포스터 검색 |
| openDt | `20261118` — **박스오피스와 형식이 다름(하이픈 없음)** | 개봉일 확인 |
| genres[].genreNm | ["미스터리", "드라마"] — **여러 개** | F04 필터, F12 취향 리포트 |
| directors[].peopleNm | 박선우, 홍의정 — **여러 명** | F12 자주 본 감독 |
| nations[].nationNm | 한국 | F04 필터, F12 |
| audits[].watchGradeNm | 15세이상관람가 | 상세 화면 |
| showTm, prdtYear, typeNm, prdtStatNm | 상영 시간, 제작 연도, 장편, 개봉 | 상세 화면 |
| actors, companys, staffs | (이번엔 안 씀) | |

## A3. 실제 응답에서 발견한 것 (설계에 반영할 것)
1. **하루 10위 제한 확인** → PRD 12절 위험 그대로. 10위 밖으로 나간 날부터는 그 영화 기록이 없음
2. **재개봉 영화** — 2026-11-22 6위 "라라랜드"의 openDt가 `2016-12-07`, 누적 관객 390만(첫 개봉 포함 누적으로 보임) → "개봉 N일차"를 openDt로 계산하면 3,600일차가 됨. F06·F07에서 재개봉작을 어떻게 다룰지 정해야 함 (예: 처음 10위에 들어온 날을 1일차로 / 비교 대상에서 빼기)
3. **장기 흥행** — 2위가 9/30 개봉인데 아직 10위 안 → 롱런 통계(F13) 재료로 좋음
4. **장르·감독·국가가 배열** → DB에서 영화 1 : 장르 N 표로 나눌지, 쉼표 문자열로 둘지 설계 때 결정
5. **날짜 형식 두 가지**(`2026-11-18` / `20261118`)와 **숫자가 문자열** → 파싱 함수에서 한곳에 모아 처리
6. **오류가 HTTP 200** → `faultInfo` 확인을 API 호출 함수 안에 넣기
7. **더 넓게 불러 본 결과 (P031)** — 830줄·297편 실측은 `docs/db-design-review.md` 0절(K1~K28). 특히: 없는 영화 코드는 `faultInfo` 없이 값이 모두 null(K24), 날짜 형식 오류는 errorCode 320103(K25), 개봉일 빈 값은 공백 한 칸(K7), 매출액은 INT를 넘음(K5)

---

# B. 서블릿 주소 (화면 요청)

## B1. 공통
- 컨텍스트 경로: `[/프로젝트명]`
- 화면 요청은 GET, 저장·수정·삭제는 POST → 처리 뒤 redirect (새로고침 중복 저장 막기, PRG)
- 검색·정렬·페이지 파라미터 이름: `q`, `sort`, `page`, [ ]
- 깨진 주소 글자는 모든 주소에서 400 (필터, EX-30)
- 실패할 때: 입력 오류는 폼으로 forward + 값 유지 + 칸별 안내 / 없는 번호는 404 화면 / 서버 오류는 500 화면

## B2. 주소 목록
| 번호 | 메서드 | 주소 | Servlet | 하는 일 | 결과(JSP / redirect) | FR |
|---|---|---|---|---|---|---|
| U-01 | GET | `/admin/collect` | CollectServlet | 저장 현황·기간 폼·최근 기록 10줄 | `admin/collect.jsp` | FR-01 |
| U-02 | POST | `/admin/collect` | CollectServlet | 기간 수집 | 성공·실패 모두 redirect U-01 (입력 오류만 400 + 같은 화면) | FR-01·03 |
| U-03 | GET | `/` | HomeServlet | 받을 수 있는 마지막 날의 박스오피스 (없으면 받음) | `home.jsp` | FR-02·05 |
| U-04 | GET | `/boxoffice?date=` | BoxOfficeServlet | 고른 날의 박스오피스 (없으면 받음) | `boxoffice.jsp` | FR-02·04·17 |
| U-05 | GET | `/movies?q=&genre=&nation=&year=&sort=&page=` | MovieListServlet | 영화 찾기 | `movies.jsp` | FR-06 |
| U-06 | GET | `/movies/detail?code=` | MovieDetailServlet | 영화 상세 + 흥행 추이 | `movie-detail.jsp` / 404 | FR-07 |
| U-07 | GET | `/compare?codes=A,B,C&metric=&add=` | CompareServlet | 흥행 비교 | `compare.jsp` | FR-08·09 |
| U-08 | GET·POST | `/join` | JoinServlet | 가입 화면 / 가입하고 바로 로그인 | `member/join.jsp` / redirect | FR-10 |
| U-09 | GET·POST | `/login` | LoginServlet | 로그인 화면 / 로그인 | `member/login.jsp` / redirect | FR-11 |
| U-10 | POST | `/logout` | LogoutServlet | 로그아웃 (GET은 405) | redirect 홈 | FR-11 |
| U-11 | GET | `/my/watched` | WatchListServlet | 관람 기록 목록 | `my/watched.jsp` | FR-12·18 |
| U-12 | GET·POST | `/my/watched/edit` | WatchEditServlet | 영화 고르기·쓰기·고치기 | `my/watch-edit.jsp` / redirect | FR-12 |
| U-13 | GET·POST | `/my/watched/delete` | WatchDeleteServlet | 지우기 확인 / 지우기 | `my/watch-delete.jsp` / redirect | FR-12 |
| U-14 | GET·POST | `/my/wish` | WishServlet | 보고 싶은 영화 / 담기·빼기 | `my/wish.jsp` / redirect | FR-13 |
| U-15 | GET | `/my/movie` | MyMovieServlet | 로그인하고 상세로 돌아옴 | redirect 상세 | FR-13 |
| U-16 | GET | `/my/report` | ReportServlet | 내 취향 리포트 | `my/report.jsp` | FR-15 |
| U-17 | GET | `/stats` | StatsServlet | 통계 | `stats.jsp` | FR-16 |

### U-01·U-02 박스오피스 수집 (01_collect, P104–P105)
- **누가**: `ADMIN`만 — `LoginFilter`가 확인 (로그인 없으면 로그인 화면, `USER`는 403). 04 전에는 이 컴퓨터에서만(C1)이었음
- **파라미터**(U-02): `from`·`to` `yyyy-MM-dd`
- **검사**: BR-02·03 (형식 → 2025-01-01 이전·받을 수 있는 마지막 날 이후를 칸마다 → 순서 → 31일), BR-17 (동시에 하나)
- **request 속성**: `status`(CollectStatus) · `logs`(List<CollectLog>) / `dbError`, `fromError` · `toError`, `collectResult` · `collectError`(redirect 뒤 한 번), `firstDay` · `firstDayText` · `lastDay` · `lastDayText` · `maxDays`
- **예외**: EX-01~08·14·22·23·25·26·28

### U-03·U-04 홈·날짜별 박스오피스 (02_boxoffice, P115–P116)
- **누가**: 모두
- **파라미터**(U-04): `date` `yyyy-MM-dd`. 없거나 비면 받을 수 있는 마지막 날. 여러 번 오면 첫 값
- **검사**(서비스): 형식 → 받을 수 있는 마지막 날보다 뒤 → 저장된 첫 날보다 앞. 어긋나도 400이 아니라 볼 수 있는 날짜 + `notice` (EX-04)
- **없는 날짜**: `CollectService.fillDay` → `FillResult`(있음·저장·받는 중·쉬는 중·실패·범위 밖). 고르지 않은 화면은 `fillRecent`로 최근 7일의 빈 날까지(S1). 고른 날짜를 못 받으면 그 날짜의 빈 상태, 기본 화면이면 저장된 가장 최근 날 + `notice`
- **request 속성**: `box`(BoxOfficePage — `rows`·`top`·`entered`·`left`·`comparable`·`notice`·`emptyTitle`·`emptyText`·`prevIso`·`nextIso`·…) / `dbError`
- **응답**: 200. DB를 못 읽으면 500 + 같은 화면 안 안내 (EX-22)
- **예외**: EX-02·04·08·22·24·25

### U-05 영화 찾기 (03_movies, P123–P124)
- **파라미터**: `q`(100자까지, 띄어쓰기 무시, 한글·영어 제목) · `genre` · `nation` · `year`(`2026` 또는 `none`) · `sort`(`acc` 기본 · `open` · `rank`) · `page`
- **검사**(BR-16): 이상한 값은 400이 아니라 기본값으로. LIKE 특수문자는 `!`로 이스케이프
- **request 속성**: `list`(MovieListPage — `search`·`total`·`rows`·`genres`·`nations`·`years`·`pages`·`lastPage`) / `dbError`
- **예외**: EX-21·22·24·27

### U-06 영화 상세 (03_movies, P123–P124)
- **파라미터**: `code` 숫자 8자리. 모양이 다르거나 없는 영화면 404 (EX-09)
- **request 속성**: `detail`(MovieDetailPage — `movie`·`stateText`·`infos`·숫자 4개·`trend`) / `dbError`
- 차트 값은 따로 내보내지 않음 — `assets/js/trend.js`가 화면의 표를 읽음 (F7)
- **예외**: EX-08·09·12·22

### U-07 흥행 비교 (06_compare, P127–P128)
- **파라미터**: `codes` 영화 코드 8자리를 쉼표로(200자·앞 3편까지) · `metric`(`acc` 기본 · `cnt` · `rank`) · `add` 더할 영화 검색 (머리 검색칸의 `q`와 겹치지 않게, V1)
- **검사**(EX-10): 이상한 코드는 빼고 `notices`. 모르는 metric은 누적
- **request 속성**: `cmp`(ComparePage — `movies`·`notices`·`results`·`nthRows`·`allRows`·`mileRows`·`examples`·`codes`·`codesWithout`·`codesPrefix`) / `dbError`
- 차트 값은 `assets/js/compare.js`가 화면의 전체 표를 읽음
- **예외**: EX-10·11·12·22·24

### U-08~U-10 회원 (04_member, P132–P133)
- **공통**: `/my/*`·`/admin/*`은 `LoginFilter`가 요청마다 확인. 화면 응답은 모두 `Cache-Control: no-store`(`NoStoreFilter`, `/assets/` 빼고 — 깨진 주소의 400은 예외). 로그인이 없으면 `/login?need=1`로
- **U-08 파라미터**: `loginId`·`password`·`password2`·`nickname`. 검사 BR-15. 오류 400 + `form`(JoinForm), DB 오류 500 + `dbError`
- **U-09 파라미터**: `loginId`·`password`. 틀리면 400 + `loginError`(어느 쪽인지 안 알림). request 속성 `hasBack`·`loginId`. **`need`**(U-08·09 GET): 필터가 보냈다는 표시. 없으면 보려던 주소를 지움, 주소 값은 받지 않음
- **성공**: 세션 번호를 바꾸고 `loginMember`(LoginMember)를 담음 → 보려던 주소(GET만, 우리 앱 안만) 또는 홈
- **이미 로그인했으면** 모두 홈으로
- **예외**: EX-13·14·16·17·22·24·29

### U-11~U-15 회원 화면 (05_watch-wish, P136–P137)
- **U-11**: `page`(글자·0·음수 → 1쪽, 넘으면 마지막 쪽). request 속성 `watch`(WatchPage)·`myFlash` / `dbError`
- **U-12 GET**: `id`(내 기록 고치기) · `code`(그 영화로 쓰기) · 둘 다 없으면 영화 고르기 `find`. 검색어 이름이 `q`면 머리 검색칸에도 보여 `find`로 함
- **U-12 POST**: `id` 또는 `code`, `day`·`rating`·`review`. 검사 BR-12. 오류 400 + `form`, 같은 날 400, 없거나 남의 것 404, 성공 302 `/my/watched`. **`id`가 있으면 `code`는 보지 않음**(영화는 못 바꿈)
- **U-12·U-13 `page`**: 목록에서 보던 쪽. 고치거나 지운 뒤 그 쪽으로(숫자가 아니면 1쪽, X2)
- **U-13**: `id`. GET은 확인만, POST가 지움. 없거나 남의 것 404
- **U-14 POST**: `action`=`add`·`remove`(그 밖 400), `code`(없는 영화 404), `from=list`면 목록으로(뺐으면 [다시 담기] 안내, X1)·아니면 상세로
- **07 종료 임박**: 홈(`/`)은 로그인했고 종료 임박인 찜이 있을 때만 request 속성 `alerts`(EndingAlerts), 찜이 0편이면 `noWish`. U-14 목록은 경고 먼저(Q1). U-14 GET은 `wishes`의 줄마다 `level`·`reason`, 그리고 `wishBasis`·`wishStale`
- **U-17**: `month`(yyyy-MM, 저장된 달만). 없거나 잘못되면 전체 기간 + `notice`. request 속성 `stats`(StatsPage) / `dbError`. 로그인 필요 없음
- **U-16**: 파라미터 없음 — 주소에 회원 번호가 없어 남의 리포트는 볼 수 없다. request 속성 `report`(ReportPage) / `dbError`
- **U-15**: `code`(숫자 8자리 아니면 404) → 302 `/movies/detail?code=`
- **공통**: 회원 번호는 세션에서만. 로그인 뒤 회원이 지워졌으면 로그아웃시키고 `/login`. **예외**: EX-13·15·18·19·22·23·24

## B3. (필요하면) JSON을 돌려주는 주소
[차트·자동완성처럼 화면 JS가 부르는 주소가 생기면 여기에 — 응답 모양 포함]

---

## C. 이름 대응표
> DB 표 정의는 `design.md` 5절 (P032). DTO 클래스 이름·Java 타입은 B절(클래스 설계) 때 확정 — 아래 DTO 필드 이름은 KOBIS 이름(camelCase)을 그대로 따른다. 화면 파라미터는 B절 서블릿 주소를 정할 때 채운다.

### C1. KOBIS JSON → DTO → DB
| KOBIS JSON | DTO 필드 | DB 칸 | 변환 (파싱 함수 한곳에서) |
|---|---|---|---|
| `movieCd` | `movieCd` | `movies.movie_cd` 외 FK 전부 | 문자열 그대로 |
| `movieNm` | `movieNm` | `movies.movie_nm` | 앞뒤 공백 제거 (EX-28) |
| `movieNmEn` | `movieNmEn` | `movies.movie_nm_en` | 공백 제거, 비면 NULL |
| 박스오피스 `openDt` `2026-11-18` / 상세 `openDt` `20261118` | `openDt` | `movies.open_dt` | 형식 두 가지를 날짜로, `" "`이면 NULL. 박스오피스 값 우선 (D11) |
| `prdtYear` · `showTm` | `prdtYear` · `showTm` | `prdt_year` · `show_tm` | 문자열 → 숫자, 비면 NULL |
| `typeNm` · `prdtStatNm` | `typeNm` · `prdtStatNm` | `type_nm` · `prdt_stat_nm` | |
| `audits[마지막].watchGradeNm` | `watchGradeNm` | `watch_grade_nm` | 마지막 항목 (D14), 공백 제거 |
| `genres[].genreNm` | `genres` (목록) | `movie_genres.genre_nm` + `seq` | 겹치는 값 거르기, 순서 보존 |
| `nations[].nationNm` | `nations` (목록) | `movie_nations.nation_nm` + `seq` | 〃 |
| `directors[].peopleNm` | `directors` (목록) | `movie_directors.director_nm` + `seq` | 〃, 0명이면 줄 없음 |
| (상세 성공 여부) | `detailLoaded` | `movies.detail_loaded` | `movieCd`가 null이면 실패 (EX-26) |
| 요청한 `targetDt` | `targetDt` | `daily_box_offices.target_dt` | |
| `rank` | `rank` | `rank_no` | 예약어라 DB 칸만 이름이 다름 |
| `rankInten` · `rankOldAndNew` | 같음 | `rank_inten` · `rank_old_and_new` | |
| `audiCnt` · `audiInten` · `audiAcc` | 같음 | `audi_cnt` · `audi_inten` · `audi_acc` | 문자열 → int |
| `audiChange` | 같음 | `audi_change` | 문자열 → 소수 한 자리 |
| `scrnCnt` · `showCnt` | 같음 | `scrn_cnt` · `show_cnt` | 문자열 → int |
| `salesAmt` · `salesAcc` | 같음 | `sales_amt` · `sales_acc` | 문자열 → **long** (int를 넘음, K5) |
| `salesShare` | 같음 | `sales_share` | 문자열 → 소수 한 자리 |

### C2. 회원이 만드는 데이터 (DTO → DB)
| DTO 필드 | DB 칸 | 비고 |
|---|---|---|
| Member `memberId` · `loginId` · `nickname` · `role` · `createdAt` | `members.member_id` · `login_id` · `nickname` · `role` · `created_at` | |
| Member `passwordHash` | `members.password_hash` | 원문 비밀번호는 DTO에도 오래 두지 않음 |
| WatchRecord `recordId` · `memberId` · `movieCd` · `watchedOn` · `rating` · `review` | `watch_records.record_id` · `member_id` · `movie_cd` · `watched_on` · `rating` · `review` | requirements 2.4의 `comment`는 DB·DTO에서 `review`(한줄평) |
| Wish `memberId` · `movieCd` · `createdAt` | `wishes.member_id` · `movie_cd` · `created_at` | |
| CollectLog `triggerType` · `fromDt` · `toDt` · `savedDays` · … | `collect_logs.trigger_type` · … | requirements 2.6의 `trigger` → `triggerType` (예약어) |

## D. 변경 기록
| 버전 | 날짜 | 무엇을·왜 | 영향 | P번호 |
|---|---|---|---|---|
| 0.20 | 2026-12-02 | U-17 | 09_stats | P159 |
| 0.19 | 2026-12-02 | U-16 | 08_report | P149 |
| 0.18 | 2026-12-02 | 홈 `noWish`, 찜 목록 순서 | 07 전체 점검 | P146 |
| 0.17 | 2026-12-02 | 홈 `alerts`, U-14 경고 속성 | 07_ending-alert | P144 |
| 0.16 | 2026-12-02 | U-12·13 `page`, U-14 다시 담기 | 05 전체 점검 | P139 |
| 0.15 | 2026-12-01 | U-11~U-15 | 05_watch-wish | P137 |
| 0.14 | 2026-12-01 | U-08·09 `need`, no-store 전체 | 04 전체 점검 | P135 |
| 0.13 | 2026-12-01 | U-08~U-10, U-01·02 권한 | 04_member | P133 |
| 0.12 | 2026-12-01 | U-07 `q` → `add` | 06 | P130 |
| 0.11 | 2026-12-01 | U-07 | 06_compare | P128 |
| 0.10 | 2026-12-01 | U-05·U-06 | 03_movies | P124 |
| 0.9 | 2026-12-01 | U-03·U-04 최근 7일 채우기, 깨진 주소 400 | 02 | P121 |
| 0.8 | 2026-11-30 | B2 U-03·U-04 홈·날짜별 | 02_boxoffice | P115–P116 |
| 0.7 | 2026-11-30 | A1 rankOldAndNew의 뜻 실측 | 02 범례 | P114 |
| 0.6 | 2026-11-30 | U-02 검사·속성에 하한과 마지막 날(낮 12시) | 01 | P114 |
| 0.5 | 2026-11-30 | A1 값이 바뀌는 시간 | 01·02 (R1 결정 대기) | P112 |
| 0.4 | 2026-11-30 | A0 https·하루 3,000회, B2 U-01·U-02 수집 | 01_collect | P104–P105 |
| 0.3 | 2026-11-23 | A1 필드 표에 DB 칸 채움, A3에 넓은 실측(P031) 연결, C절 이름 대응표(KOBIS JSON → DTO → DB, 회원 데이터) 작성 — design.md 0.2 표 정의에 맞춤 | DAO·파싱 함수 | P031–P032 |
| 0.2 | 2026-11-23 | A절: KOBIS 일별 박스오피스·영화 상세를 실제로 불러 필드·오류 모양·10위 제한·재개봉 문제 기록 | 설계 | P024 |
