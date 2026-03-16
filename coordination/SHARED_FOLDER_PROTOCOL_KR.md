# SHARED_FOLDER_PROTOCOL_KR

## 목적
공유 폴더는 **코드 병합용이 아니라 coordination/handoff 동기화용** 입니다.
즉, 두 장비가 서로의 최신 상황을 보게 만들되, 소스 충돌과 Gradle/ACL 충돌은 피하는 것이 목적입니다.

## 절대 금지
공유 폴더에 아래를 넣지 않습니다.
- `src/**`
- `.gradle/**`
- `build/**`
- `.git/**`
- 월드 세이브 / 런처 캐시 / IDE 캐시

## 공유 폴더가 가져야 할 구조
```text
<SharedRoot>/
  exports/
    desktop/
    laptop/
```

## desktop 이 push 하는 파일
- `coordination/DESKTOP_RESULT.md`
- `coordination/BLOCKER.md`
- `coordination/MANUAL_TEST_CHECKLIST.md`
- `PROJECT_STATE.md`
- `PLANS.md`
- `STATUS.md`
- `REMAINING_FIXES.md`
- `FINAL_REPORT.md`
- `.codex/workareas/desktop/runtime/cycle-ledger.jsonl`
- `.codex/workareas/desktop/runtime/state.json`

## laptop 이 push 하는 파일
- `coordination/LAPTOP_RESULT.md`
- `coordination/PIPELINE_STATE.md`
- `coordination/CURRENT_SLICE.md`
- `coordination/NEXT_SLICE_BUFFER.md`
- `coordination/ACCEPTANCE_CURRENT.md`
- `coordination/ACCEPTANCE_NEXT.md`
- `coordination/UTTERANCE_PACK_CURRENT_KR.md`
- `coordination/UTTERANCE_PACK_NEXT_KR.md`
- `prompts/companion_system_prompt.txt`
- `prompts/output_schema.json`
- `.agents/skills/minecraft-omni-interaction/assets/nlu_golden_set_kr.json`
- `.codex/workareas/laptop/runtime/cycle-ledger.jsonl`
- `.codex/workareas/laptop/runtime/state.json`

## pull/push 타이밍
- cycle 시작 직전: `PullPush`
- cycle 끝난 뒤 다음 cycle 전: `PullPush`

## merge 원칙
- shared folder 로 source merge 하지 않습니다.
- source merge 는 gate 통과 patch 를 Git branch 로 커밋한 뒤 수행합니다.
- shared folder 는 상대 기기의 최신 result / current slice / prompt 자산을 로컬 clone 에 반영하는 용도만 맡습니다.
