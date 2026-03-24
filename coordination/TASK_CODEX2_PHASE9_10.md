# CODEX2 지시서 — Phase 9 + Phase 10 (채굴 심화 → 수집 완성도)

## 완료 체크리스트
- [x] [A] `PIPELINE_STATE` 를 `mining.requested_count.progress_truthful_stop.v1` 기준으로 승격하고, 세션 종료 시 `mining.missing_tool_or_unreachable.truthful_abort.v1` 를 current 로 갱신
- [x] [B] requested count 채굴, 진행도 보고, truthful stop 메시지 구현
- [x] [C] unreachable / danger truthful abort 및 retarget 흐름 구현
- [x] [D] 요청 수량 기반 채굴 반경 동적 확장 구현
- [x] [E] `Dig*` 대상 테스트 통과 후 전체 build 재검증
- [x] [F] gather 중 인벤토리 full 시 BLOCKED truthful abort 구현
- [x] [G] `pickup_drops` exact / family filter 정확성 강화
- [x] [H] `chop_tree` 를 나무 그루 단위로 카운트하도록 보정
- [x] [I] Dig/Gather 중복 픽업 경합을 `ItemEntity.isAlive()` 가드와 백그라운드 픽업 제한으로 점검/수정
- [x] [J] `STATE`, `PIPELINE_STATE`, 결과 문서 갱신 및 `gather.*` 대상 테스트 sandbox blocker 기록

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기
2. `coordination/PIPELINE_STATE.md` 읽기 — current slice 확인
3. 이 파일의 체크리스트 순서대로 실행

## 소유 파일
- `src/main/java/dev/aicompanion/mod/build/DigController.java`
- `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- `src/test/java/dev/aicompanion/mod/build/DigController*.java`

---

## Phase 9 — mining.requested_count slice + missing_tool slice

### [A] PIPELINE_STATE 승격 ★최우선
- `coordination/PIPELINE_STATE.md` 수정:
  - CURRENT_SLICE_ID: `mining.requested_count.progress_truthful_stop.v1`
  - CURRENT_SLICE_STATUS: `in_progress`
  - LAST_DESKTOP_RESULT: `mining.single_target 완료`
- `coordination/CURRENT_SLICE.md` 내용을 `mining.requested_count` 내용으로 교체
- `coordination/NEXT_SLICE_BUFFER.md` 에 `mining.missing_tool_or_unreachable.truthful_abort.v1` 준비

### [B] mining.requested_count.progress_truthful_stop.v1 구현
작업 전 읽을 파일: `DigController.java` 전체, `coordination/NEXT_SLICE_BUFFER.md`

구현 목표:
- "석탄 5개 캐줘" → DigController가 5개 완료까지 반복 채굴
- 채굴 중 진행도 보고: "석탄 2/5개 채굴 완료" (매 블록 완료 시 또는 3개 단위로)
- 요청 수량 도달 시 truthful stop: "석탄 5개 모두 채굴 완료"
- 도중 타겟 없음(범위 내 해당 광물 없음): "범위 내 석탄이 없어서 멈췄어요 (3/5개 완료)"
- 도중 위험 감지: "위험해서 잠시 멈췄어요 (2/5개 완료)"
- 현재 `blocksDiggedThisTask` 카운터를 활용하여 위 모든 케이스 구현

테스트:
- 5개 요청 → 5번 breakBlock → "5개 완료" 메시지 확인
- 5개 요청 → 타겟 3개만 존재 → "범위 내 없어서 멈춤 (3/5)" 메시지 확인
- 중간 진행도 메시지 형식 확인

### [C] mining.missing_tool_or_unreachable.truthful_abort.v1 구현
Phase 8에서 기초를 만들었으므로 이번에 완성:

- 도구 없음 abort (이미 구현):
  - 채굴 시작 전 인벤토리 도구 확인
  - 없으면 즉시 abort + "곡괭이가 없어서 채굴할 수 없어요" (이미 구현됨, 테스트 보강)
- unreachable abort (신규):
  - navigation path가 없어서 target에 도달 불가한 경우 감지
  - `companion.getNavigation().isIdle() && !isCloseEnough(target)` 일정 tick 지속 → abort
  - abort 메시지: "저 블록에 접근할 수 없어서 다른 블록을 찾을게요"
  - 다른 블록으로 자동 전환 (없으면 task 종료)
- danger abort (신규):
  - CombatController에서 위험 감지 신호 받을 때 DigController 일시 중단
  - 위험 해소 후 자동 재개 (기존 로직 있으면 확인, 없으면 추가)

테스트:
- unreachable: path 없음 30tick → abort 메시지 확인
- danger: 위험 신호 → 중단 → 해소 → 재개 흐름 확인

### [D] DigController 채굴 범위 동적 조정
- 현재 탐색 반경이 고정값이면: 요청 수량이 클수록 반경을 넓히는 로직 추가
  - 예: 1~3개 요청 → 반경 6, 4~10개 → 반경 10, 11개 이상 → 반경 16
- 단, 반경 최대 32 제한
- 테스트: item_count=10 → 탐색 반경 10 이상 확인

### [E] Phase 9 검증
- `./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 통과
- `./gradlew build --no-parallel` 통과
- STATE.md CODEX2 Phase 9 완료 표시
- PIPELINE_STATE.md 업데이트

---

## Phase 10 — 수집 완성도 + 인벤토리 연동

### [F] GatherController 인벤토리 꽉 찼을 때 truthful abort
- 수집 중 companion 인벤토리가 꽉 찼을 때 truthful abort
- 감지: `companion.getInventory().getEmptySlot() == -1`
- 메시지: "인벤토리가 꽉 찼어요. 먼저 정리해야 할 것 같아요"
- task 상태를 BLOCKED로 변경하고 이유 기록
- 테스트: 인벤토리 꽉 찬 상태 → gather 시도 → abort 메시지 확인

### [G] pickup_drops 아이템 필터 정확성 강화
- "다이아몬드만 주워" → item_target=diamond → diamond item entity만 수집, 나머지 무시
- "무기 관련 아이템 주워" → RegistryLexicon.resolveItem()로 매핑 후 필터
- 현재 구현에서 필터가 substring 비교인지 exact match인지 확인 후 정확성 보완
- 테스트: diamond 필터 → iron item 무시, diamond item 수집 확인

### [H] chop_tree 수량 카운트 정확성 강화
- "참나무 5개 베줘" → 정확히 5개 원목 breakBlock 후 완료
- 잎(leaves) 블록은 카운트에 포함하지 않음 확인
- 연결된 원목(세로로 이어진 줄기) 전체를 하나의 나무로 카운트하는 로직 확인
  - 현재 블록 단위 카운트이면: 세로 연결 원목을 하나의 그룹으로 묶는 로직 추가
- 테스트: 3층짜리 참나무 → 나무 1그루 카운트(블록 3개), 요청 수=1이면 완료

### [I] GatherController + DigController 연계 — 채굴 후 자동 정리
- 채굴 완료 후 GatherController를 통해 드롭 아이템 자동 수집하는 연계 확인
- DigController.enqueuePendingDrop() → GatherController가 아닌 DigController 내부 pickup 로직인지 확인
- 두 컨트롤러가 같은 ItemEntity를 중복 수집하는 버그 가능성 점검
- 중복 수집 버그 있으면 수정: ItemEntity.isAlive() 체크 추가

### [J] Phase 10 검증
- `./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 통과
- `./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel` 통과
- `./gradlew build --no-parallel` 통과
- TASK_CODEX2_PHASE9_10.md 전체 [x] 처리
- STATE.md CODEX2 Phase 10 완료 표시
- PIPELINE_STATE.md: mining.requested_count → completed, mining.missing_tool → current

---

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test \
  --tests "dev.aicompanion.mod.build.Dig*" --no-parallel

GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test \
  --tests "dev.aicompanion.mod.gather.*" --no-parallel

GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```

## 이번 세션 검증 결과
- `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 통과
- `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel` 는 sandbox daemon socket 제한(`java.net.SocketException: Operation not permitted`)으로 bootstrap 단계에서 차단
- `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel` 통과
