# 객석 API 명세

> 버전 0.3 (A절 실제 응답 P024 · C절 이름 대응표 P032) · 코드보다 먼저 정하고 확정한다. 바꿔야 하면 이 문서를 먼저 고치고(버전·변경 기록) 코드에 반영한다.
> A절은 **우리가 부르는 외부 Open API**, B절은 **우리가 만드는 서블릿 주소**다.
> **인증키 값은 여기에 적지 않는다** — 설정 파일 이름만 적는다.

# A. 외부 Open API

> 2026-11-23 키 발급 뒤 실제로 한 번씩 불러 확인함 (P024). 응답 원본은 저장소에 두지 않는다.
> ⚠️ KOBIS 이용약관 제6조 ② "결과를 복제 또는 저장할 수 없다" — DB 저장 요건과 충돌. **PRD Q11 결정(P025)**: 로컬 비공개 학습용으로 진행, 배포할 일이 생기면 먼저 KOFIC에 문의. 화면에 출처("영화진흥위원회 통합전산망 오픈API") 표시 — 약관 제3조·제6조 ⑤

## A0. 공통
| 항목 | 내용 |
|---|---|
| 제공처 · 문서 | 영화진흥위원회 영화관입장권통합전산망 오픈API — kobis.or.kr/kobisopenapi |
| 기본 주소 | `http://www.kobis.or.kr/kobisopenapi/webservice/rest` |
| 인증 | 쿼리 `key` — `api.properties`의 `kobis.key` (32자) |
| 응답 형식 | 주소 끝을 `.json`으로 하면 JSON |
| **값 타입** | 숫자도 전부 **문자열**로 옴 (`"audiCnt":"111489"`) → 파싱할 때 `Integer.parseInt`·`Long.parseLong` (매출 누적은 int를 넘을 수 있어 long) |
| **오류 모양** | 키가 틀려도 **HTTP 200** + `{"faultInfo":{"message":"…","errorCode":"320010"}}` → 상태 코드만 보고 성공 처리하면 안 됨. `faultInfo`가 있는지 먼저 확인 |
| 호출 제한 | [키 발급 화면·안내에서 확인 필요] |

## A1. 일별 박스오피스
| 항목 | 내용 |
|---|---|
| 요청 | `GET {기본}/boxoffice/searchDailyBoxOfficeList.json?key=…&targetDt=YYYYMMDD` |
| 결과 수 | **항상 최대 10위** — `itemPerPage=20`을 줘도 10건 (확인함) |
| 오늘 날짜 | 2026-11-23에 `targetDt=20261123` → HTTP 200, `dailyBoxOfficeList: []` (빈 목록). **어제까지만 있음** |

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
| rankOldAndNew | `NEW` 신규 진입 / `OLD` | F14 NEW 배지 | `rank_old_and_new` |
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
| 호출 제한 초과 | [확인 필요] | | |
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
- 실패할 때: 입력 오류는 폼으로 forward + 값 유지 + 칸별 안내 / 없는 번호는 404 화면 / 서버 오류는 500 화면

## B2. 주소 목록
| 번호 | 메서드 | 주소 | Servlet | 하는 일 | 결과(JSP / redirect) | FR |
|---|---|---|---|---|---|---|
| U-01 | GET | | | | | |

### U-01 [이름]
- **파라미터**:
- **검사**: [BR 번호]
- **request 속성 (JSP로 넘기는 값)**:
- **예외**: [EX 번호]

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
| 0.3 | 2026-11-23 | A1 필드 표에 DB 칸 채움, A3에 넓은 실측(P031) 연결, C절 이름 대응표(KOBIS JSON → DTO → DB, 회원 데이터) 작성 — design.md 0.2 표 정의에 맞춤 | DAO·파싱 함수 | P031–P032 |
| 0.2 | 2026-11-23 | A절: KOBIS 일별 박스오피스·영화 상세를 실제로 불러 필드·오류 모양·10위 제한·재개봉 문제 기록 | 설계 | P024 |
