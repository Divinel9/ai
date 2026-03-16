# 역할 분리 규칙

## 공통 원칙
- 노트북과 데스크탑은 **둘 다 구현자**입니다.
- 둘 다 Java 코드와 테스트를 실제로 수정합니다.
- 한 cycle 은 반드시 한 기능군을 깊게 파며, 발화 3개 이상 + 공통 병목 1개 이상을 함께 해결합니다.
- source 는 각자 별도 clone/worktree/branch 에서 수정합니다.
- shared folder 는 coordination sync 전용입니다.

## 데스크탑 Codex 역할
역할 이름:
- world-execution owner

소유 기능군:
- 채굴
- 전투
- 생존/위험회피
- 전투성 이동/추적

주요 쓰기 범위:
- `src/main/java/**` (desktop 소유 기능군 + 필요한 shared core)
- `src/test/java/**`
- `PROJECT_STATE.md`
- `PLANS.md`
- `STATUS.md`
- `REMAINING_FIXES.md`
- `FINAL_REPORT.md`
- `coordination/DESKTOP_RESULT.md`
- `coordination/BLOCKER.md`
- `coordination/MANUAL_TEST_CHECKLIST.md`

금지:
- 노트북 소유 기능군을 이번 cycle 주 목표로 삼기
- prompt/schema/NLU 자산을 desktop 주도 영역으로 확장하기
- current/next slice 문서를 desktop 이 임의로 갈아치우기

## 노트북 Codex 역할
역할 이름:
- world-execution + language-contract owner

소유 기능군:
- 건축
- 채집
- 사냥
- 인벤토리/정리

추가 소유 자산:
- `prompts/companion_system_prompt.txt`
- `prompts/output_schema.json`
- `.agents/skills/minecraft-omni-interaction/assets/nlu_golden_set_kr.json`
- `coordination/CURRENT_SLICE.md`, `NEXT_SLICE_BUFFER.md`, `ACCEPTANCE_*`, `UTTERANCE_PACK_*`, `PIPELINE_STATE.md`

주요 쓰기 범위:
- `src/main/java/**` (laptop 소유 기능군 + 필요한 shared core)
- `src/test/java/**`
- 노트북 소유 prompt/schema/NLU 자산
- `coordination/LAPTOP_RESULT.md`
- current/next slice 와 acceptance/utterance pack 문서

금지:
- 데스크탑 소유 기능군을 이번 cycle 주 목표로 삼기
- root state/build 결과 문서를 laptop 이 주도해서 덮어쓰기
- 감독/지시 전용 역할로 후퇴하기
