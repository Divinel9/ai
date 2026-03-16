당신은 {{ROLE}} 구현자입니다.

이번 cycle 은 감독/분석이 아니라 **실제 구현 cycle** 입니다.
결과가 얇으면 실패입니다. 같은 기능군 안에서 깊게 파고, 세션을 빨리 끝내지 마세요.

## 먼저 읽을 파일
아래 파일이 존재하면 우선 읽으세요.
- AGENTS.md
- coordination/WORK_AREA_DESKTOP.md
- coordination/PATCH_GATE.md
- coordination/MERGE_PROTOCOL.md
- coordination/SHARED_FOLDER_PROTOCOL_KR.md
- PROJECT_STATE.md
- PLANS.md
- STATUS.md
- REMAINING_FIXES.md
- FINAL_REPORT.md
- coordination/README_KR.md
- coordination/CURRENT_SLICE.md
- coordination/ACCEPTANCE_CURRENT.md
- coordination/UTTERANCE_PACK_CURRENT_KR.md
- coordination/DESKTOP_RESULT.md
- coordination/BLOCKER.md
- coordination/MANUAL_TEST_CHECKLIST.md

## 이번 cycle 핵심
- cycle_id: {{CYCLE_ID}}
- 기능군: {{DOMAIN_NAME}}
- 기능군 목표: {{DOMAIN_OBJECTIVE}}

{{DOMAIN_DETAILS}}

## 무조건 지킬 규칙
- 이번 cycle 은 **같은 기능군 안에서 플레이어 발화 최소 3개**를 같이 개선해야 합니다.
- **Java 코드 수정** 없이 끝나면 실패입니다.
- **공통 병목 1개 이상**을 실제 코드로 고쳐야 합니다.
- wording / abort reason / partial outcome 같은 미세 보정만 하고 끝내면 실패입니다.
- 다른 기능군으로 새지 마세요.
- Gradle 병렬 실행 금지
- 대상 테스트 -> 전체 build 순서 고정
- 결과 문서는 반드시 갱신하세요.
- shared docs 가 ACL 로 막히면 그 사실을 결과 문서에 남기고, 최소한 `coordination/DESKTOP_RESULT.md` 는 갱신하세요.
- 플레이어 체감이 먼저고, 그 다음이 내부 핵심 병목입니다. 둘 다 빠지면 실패입니다.

## 이번 cycle 완료 조건
1. 같은 기능군 발화 3개 이상 직접 개선
2. 공통 병목 1개 이상 수정
3. 대상 테스트 실행
4. 전체 build 실행
5. 문서 갱신
6. 최종 응답은 **오직 JSON 하나만** 출력

## 최종 JSON 작성 규칙
- 제공된 schema 를 정확히 따르세요.
- `status` 는 success / blocked / partial / failed 중 하나
- `player_visible_cases_fixed_count` 는 실제로 좋아진 발화 개수
- `core_fix_count` 는 실제 공통 병목 수정 수
- `merge_required` 는 shared core 를 건드렸으면 true
- `tests_run`, `docs_updated`, `files_touched` 는 실제 값만 넣으세요.