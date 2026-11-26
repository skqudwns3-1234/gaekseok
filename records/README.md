# 보고서 재료

> **보고서 양식이 아직 안 나왔다 (2026-11-19).** 아래 매핑은 React 과제 보고서(「2026_React Project Report」) 목차를 기준으로 잡은 임시안이다. 같은 교수님 양식일 가능성이 높아 그대로 두고, 양식이 나오면 목차 번호만 고친다.
> 보고서를 쓸 때 Claude에게 **"보고서 작성하자"** 라고 하면 이 파일들을 읽고 항목별 초안과 빠진 부분을 알려 준다.

## 보고서 목차(임시) ↔ 재료 파일

| 보고서 항목 (React 양식 기준) | 재료 파일 | 누가 · 언제 |
|---|---|---|
| 1.1 기본 정보 (기간, 총 소요 시간, AI 도구, 개발 환경, GitHub 주소) | `02_dev-log.md` 상단 표 | Claude가 수시로 갱신 |
| 1.2 서비스 소개 · 핵심 기능 · 최종 화면 | `01_planning.md` §3, `screenshots/` | 기획 확정 시 / 마지막에 캡처 |
| 2.1 서비스 아이디어 | `01_planning.md` §1 | **본인이, AI와 상의하기 전에** |
| 2.2 AI를 활용한 요구사항 구체화 (초기 프롬프트, AI 제안, 채택 판단) | `01_planning.md` §2 + `prompt-log.md` | Claude 기록 + 본인 판단 |
| 2.3 최종 요구사항 · 분석 질문 | `01_planning.md` §3–4, `../docs/requirements.md` | 기획 확정 시 |
| (JSP 과제 추가 예상) 외부 API 조사·선정, DB 설계, MVC 구조 | `01_planning.md` §2 API 비교, `../docs/api-spec.md`, `../docs/design.md` | 설계 때 |
| 3.1 사례 1 기능 구현 | `02_dev-log.md` | 기능이 완성될 때마다 |
| 3.1 사례 2 오류 해결 | `03_errors-and-tests.md` | 오류가 날 때마다 |
| 3.1 사례 3 품질 개선 (전후 비교) | `04_improvements.md` + `screenshots/` | 개선할 때마다 (개선 전 캡처 필수) |
| PART 4 – AI 생성 코드 구조 분석 | `05_code-analysis.md` | 구현 중·뒤, 본인 이해 중심 |
| PART 4 – 코드 검증 사례 | `03_errors-and-tests.md` 검증 표, `../docs/test-cases.md` | 수시 |
| PART 6 역량 자기평가 | `06_self-assessment.md` | **본인이, 시작 전 + 종료 후** |
| PART 7 종합 분석 · 최종 성찰 | `07_reflection.md` | 느낄 때마다 한 줄씩 |
| 모든 "프롬프트 원문" 칸 | `prompt-log.md` (P001…) | 훅이 자동 기록 |

## 나중에 되돌릴 수 없는 것 — 미리 챙기기
- [ ] `06_self-assessment.md`의 **시작 전** 점수 채우기 — **보류 (P006)**: 양식에 자기평가가 있을 때만 채우기로 함
- [ ] `01_planning.md` §1 초기 아이디어를 **AI와 상의하기 전에** 직접 쓰기 (2.3 "처음 요구사항에서 부족했던 부분"의 비교 대상)
- [ ] UI를 고치기 전에는 항상 **개선 전 화면 캡처**
- [ ] 오류 메시지는 요약하지 말고 **원문 그대로** 붙여넣기 (Tomcat 콘솔·스택 트레이스 포함)

## 규칙
- 번호: 프롬프트 `P001`, 오류 `E01`, 개선 `I01`
- 캡처 파일명: `screenshots/I01-before.png`, `screenshots/E02-error.png`, `screenshots/final-main.png`
- Claude Code 밖의 AI 도구(ChatGPT, Gemini 등)를 썼다면 그 프롬프트와 답을 Claude에게 붙여넣고 "기록해줘"라고 하면 로그에 남긴다
- 프롬프트는 이 폴더(`Desktop\BackEnd Project`)를 작업 폴더로 연 세션에서만 자동 기록된다
