# CODEX2 지시서 — 채굴/굴착 도메인 (Phase 2 → Phase 3 완주)

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기 → 현재 단계 확인
2. 이 파일의 체크리스트 확인 → 미완료 항목부터 시작
3. 이어지는 세션이면 DESIGN.md 읽지 말 것

---

## 소유 파일
- `src/main/java/dev/aicompanion/mod/build/DigController.java`
- `src/test/java/dev/aicompanion/mod/build/DigControllerProgressTest.java`
- `src/test/java/dev/aicompanion/mod/build/DigControllerToolSelectionTest.java`
- `src/test/java/dev/aicompanion/mod/build/` (새 테스트 파일)

---

## 작업 전 반드시 읽을 파일 (순서대로)
1. `coordination/STATE.md`
2. `src/main/java/dev/aicompanion/mod/build/DigController.java` (전체 — 구조 파악 필수)
3. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — applyDig() 메서드
4. `src/main/java/dev/aicompanion/mod/dialogue/RegistryLexicon.java`

---

## 배경 지식
- DigController는 `terrain_target` 문자열로 작업을 구분한다
- ActionRegistry.applyDig()가 CompanionTask의 params에서 `terrain_target`을 읽어 DigController에 전달
- 현재 처리: `"dig near player"`, `"flatten near player"`, `"mine_[블록명] near player"` 등
- 추가할 값: `"tunnel forward"`, `"stairs down"`, `"quarry area"`, `"clear area near player"`, chop은 gather 경로

---

## Phase 2 작업 목록

### [A] tunnel_forward — 앞으로 터널 파기
- [x] DigController에서 `terrain_target.contains("tunnel")` 분기 추가
- [x] 캐릭터가 바라보는 방향 기준 2칸 높이 × 1칸 너비 직선 굴착
- [x] 기본 길이 10블록, slots에 `length` 있으면 사용
- [x] 굴착 대상 블록 목록 미리 계산 → 기존 worklist 패턴 재사용
- [ ] 용암/심연 감지 시 정지 후 보고

### [B] stairs_down — 계단식 하강 굴착
- [x] `terrain_target.contains("stairs")` 분기 추가
- [x] 1칸 내려갈 때 1칸 앞으로: 블록 순서 = (x, y, z), (x, y-1, z+1), (x, y-2, z+2) ...
- [x] 머리 위 블록(y+1)도 함께 제거하여 2칸 높이 확보
- [x] 기본 깊이 15블록, slots에 `depth` 있으면 사용
- [x] 횃불 인벤토리 있으면 5블록마다 벽에 설치 (선택)

### [C] quarry — 구역 채석
- [x] `terrain_target.contains("quarry")` 분기 추가
- [x] slots에서 `width`/`depth` 파싱, 없으면 기본 5×5
- [x] 기존 areaColumnWorklist 패턴 재사용 (flatten_area 코드 참고)
- [x] 지정 깊이 또는 바닥(y=-64)까지 굴착
- [x] 각 열(column) 완료마다 진행도 로그

### [D] clear_area — 구역 철거/정리
- [x] `terrain_target.contains("clear")` 분기 추가
- [x] 반경 4블록 내 공중 블록(아래가 공기인 블록) 제거
- [x] 천연 블록(흙/돌/잔디/모래) 제외하고 인공 구조물 블록만 제거
  - 판별: `block.getHardness() >= 0` 이고 `!Tags.Blocks.NATURAL` 계열 확인
  - 단순화 가능: Blocks.AIR, Blocks.CAVE_AIR가 아닌 블록 중 Blocks.STONE, DIRT, GRASS_BLOCK, SAND, GRAVEL 제외

### [E] chop_tree — 벌목
- [x] `terrain_target.contains("chop")` 분기 추가
- [x] 인근 16블록 내 원목 블록(oak_log, birch_log 등) 탐색
- [x] 원목 → 위로 연결된 원목 전부 제거 (잎은 선택)
- [x] slots에 `tree_type` 있으면 해당 수종만 탐색
  - RegistryLexicon.resolveBlock()로 "oak", "birch" 등 매핑
- [x] slots에 `item_count` 있으면 해당 원목 수량만큼만

### [F] 테스트 작성
- [x] tunnel_forward: 바라보는 방향 기준 블록 좌표 목록 생성 테스트
- [x] stairs_down: 계단 패턴 10칸 블록 순서 테스트
- [x] quarry: 5×5 기본값 블록 목록 크기 테스트
- [x] chop_tree: 수종 필터링 테스트 (oak만 요청 시 birch 제외)

---

## Phase 3 작업 목록

### [G] DigController — 위험 감지 공통 개선
- [x] tunnel/stairs/quarry 진행 중 용암 블록 인접 감지 시
  - 작업 일시 중단
  - [ ] CompanionTask에 `"blocked_reason": "lava_detected"` 기록
  - [x] 플레이어에게 채팅 알림

### [H] DigController — 도구 선택 개선
- [x] chop_tree 시 도끼 우선 장착 (현재 곡괭이 우선인지 확인)
- [x] tunnel/stairs/quarry 시 재료별 최적 도구 자동 선택
  - 돌 계열 → 곡괭이, 흙/모래 → 삽, 원목 → 도끼
  - 기존 ToolSelection 로직 확인 후 분기 추가

### [I] 테스트 보완 & 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 전체 통과
- [x] `./gradlew build --no-parallel` 통과
- [ ] STATE.md CODEX2 항목 전부 [x] 업데이트

---

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test \
  --tests "dev.aicompanion.mod.build.Dig*" \
  --no-parallel

GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```

---

## 완료 후 할 일
1. 이 파일 체크리스트 [x] 처리
2. `coordination/STATE.md` CODEX2 항목 업데이트
3. ActionRegistry 연결 필요한 부분: `// TODO(CODEX2→LEAD): chop_tree GATHER_RESOURCE 분기 확인` 주석

---

## Phase 5 작업 목록 — pickup_drops 실제 동작 확인 및 보완

### [J] GatherController — "dropped_items" 경로 추적 및 보완
- [x] 작업 전 반드시 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/gather/GatherController.java` — tick() 진입점, normalizeResourceQuery(), ItemEntity 처리 구간 전체
  2. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — applyPickupDrops() (약 10줄)

- [x] 확인 목표:
  - [x] `applyPickupDrops()`가 `requestedResource = "dropped_items"` 로 설정
  - [x] GatherController.tick()에서 directive == GATHER_RESOURCE 진입 후
    `normalizeResourceQuery("dropped_items")` 반환값이 무엇인지 추적
  - [x] ItemEntity 픽업 로직(2440번대 라인)이 "dropped_items" query로도 동작하는지 확인

- [ ] 문제 발견 시 수정:
  - [x] `normalizeResourceQuery()`가 "dropped_items"를 "" 로 반환하거나 무시하는 경우:
    - [x] query == "dropped_items" 이면 근처 모든 ItemEntity를 대상으로 픽업하는 분기 추가
    - [x] 반경은 GatherController 기존 상수 재사용 (예: `6.0D`)
  - [x] 이미 정상 동작하면 수정 없이 확인 결과만 메모에 기록

- [ ] 테스트:
  - [x] GatherController의 ItemEntity 픽업 흐름이 "dropped_items" query로 동작하는지 단위 테스트 추가
    (`DigControllerProgressTest` 패턴 참고)

### [K] 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel` 또는 관련 테스트 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] 이 파일 [J][K] 체크리스트 [x] 처리, STATE.md CODEX2 항목 업데이트

---

## 메모
- `clear_area`는 현재 "아래가 공기인 공중 구조물" + 비천연 블록 제거로 구현됨
- `chop_tree`는 탐색 반경 16블록, `RegistryLexicon.resolveBlock()` 기반 수종 필터까지 반영됨
- `quarry`는 `areaColumnWorklist`를 재사용하고 column 완료 시 로그를 남기도록 보강됨
- 용암/심연 감지는 일시 중단 + 플레이어 채팅 알림까지 구현했고, `CompanionTask` params에 직접 `blocked_reason` 저장하는 형태는 아직 미구현
- Phase 5 [J][K] 검증은 완료됨. 중간에 `ActionRegistry` 위치 해석 메서드 누락으로 막혔으나 복구 후 gather 테스트/전체 빌드 재통과 확인

---

## Phase 6 작업 목록 — 채굴/수집 완성도

> 우선순위 순서대로 수행. 모두 완료 후 [P] 검증 실행.

### [L] SlotExtractor 통합 ★최우선
DigController와 GatherController에서 수량/반경을 직접 파싱하는 코드가 중복됨.
`SlotExtractor`로 교체하여 일관성 확보.

- [ ] 작업 전 읽을 파일:
- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/dialogue/SlotExtractor.java` — 전체
  2. `src/main/java/dev/aicompanion/mod/build/DigController.java` — `length`, `depth`, `width` 파싱 구간
  3. `src/main/java/dev/aicompanion/mod/gather/GatherController.java` — `item_count`, `radius` 파싱 구간

- [x] 구현:
  - DigController에서 `params.has("length") ? params.get("length").getAsInt() : 10` 형태로 직접 읽는 부분
    → `SlotExtractor.extractQuantity(stringParam(params, "length"))` 또는 동등한 방식으로 교체
  - GatherController에서 반경/수량 직접 파싱도 동일하게 교체
  - SlotExtractor에 `extractIntParam(JsonObject params, String key, int defaultValue)` 헬퍼 추가 (필요시)

- [x] 테스트: 기존 Dig* 테스트, gather 테스트 그대로 통과 확인 (회귀 없음)

---

### [M] GatherController — pickup_drops 향상
현재 "dropped_items" 쿼리는 근처 모든 ItemEntity를 무조건 줍는다.
아이템 필터(item_target 슬롯)와 반경(radius 슬롯)을 지원하도록 개선.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/gather/GatherController.java` — "dropped_items" 분기 전체
  2. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — `applyPickupDrops()` 메서드

- [x] 구현:
  - `applyPickupDrops()`: `item_target` 슬롯 있으면 `requestedResource = "dropped:" + resolvedItem` 형태로 저장
    예: "다이아 주워" → `requestedResource = "dropped:diamond"`
  - GatherController "dropped_items" 분기:
    - `requestedResource.startsWith("dropped:")` 이면 접두사 제거 후 item ID 필터 적용
    - `requestedResource.equals("dropped_items")` 이면 기존처럼 전체 수집
  - radius 슬롯 있으면 `SlotExtractor.extractRadius(text)` 결과로 픽업 반경 오버라이드

- [x] 테스트: "다이아만 주워" → item_target=diamond 필터로 diamond item entity만 수집, 나머지 무시

---

### [N] KoreanIntentHeuristics — 채굴/수집 발화 변형 보강
현재 dig/gather 트리거 키워드가 협소하여 자연스러운 한국어 발화를 놓침.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java` — dig/gather 분기 (약 40~60번 라인대)
  2. `coordination/STATE.md` — 소유권 확인

- [x] 구현: 다음 변형 키워드 추가
  - tunnel_forward: "앞으로 파줘", "직진 굴착", "터널 뚫어줘", "길 내줘"
  - stairs_down: "아래로 파줘", "내려가는 길", "계단 파줘", "지하로 내려가"
  - quarry: "채석장", "넓게 파줘", "구역 전체 파", "광산 만들어"
  - clear_area: "여기 치워줘", "주변 정리해줘", "구조물 철거", "깔끔하게 해줘"
  - chop_tree: "나무 베어줘", "벌목해줘", "나무 잘라줘", "통나무 모아줘"
  - pickup_drops: "드랍 주워", "떨어진 거 주워", "아이템 가져와", "바닥에 있는 거"
  - mine 공통: "캐줘", "캐와줘", "채굴해줘" (현재 있는지 확인 후 누락분만 추가)

- [x] 주의: 기존 키워드 삭제 금지. 기존 has() 목록에 append만 할 것.

- [x] 테스트: 추가한 발화 변형 중 3개 이상을 NluGoldenSetTest 또는 별도 테스트로 커버

---

### [O] DigController — 작업 완료 요약 기록
작업 완료 시 채굴한 블록 수, 수집한 아이템을 CompanionTask result에 기록하여
플레이어가 결과를 확인할 수 있게 함.

- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/build/DigController.java` — 작업 완료 분기 (worklist 소진 시점)
  2. `src/main/java/dev/aicompanion/mod/task/CompanionTask.java` — `result` 필드 또는 `recordRuntimeActionResult*` 패턴

- [x] 구현:
  - DigController에 `private int blocksDiggedThisTask = 0;` 카운터 추가
  - 블록 제거 성공 시마다 카운터 증가
  - worklist 소진(완료) 시 `recordRuntimeActionResultForActiveTask(true, blocksDiggedThisTask + "블록 채굴 완료", ...)` 호출
  - CompanionTask에 `blockedReason` 이미 있으면 동일 패턴으로 `completionSummary` 필드 추가 (선택)
  - 플레이어에게 완료 채팅 전송: "채굴 완료! 총 N블록 제거했어요"

- [x] 테스트: worklist 10개짜리 소진 후 result에 "10블록" 포함 문자열 존재 확인

---

### [P] Phase 6 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 통과
- [x] `./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel` 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] 이 파일 [L][M][N][O][P] 체크리스트 [x] 처리
- [x] `coordination/STATE.md` CODEX2 Phase 6 완료 표시

---

## Phase 8 작업 목록 — mining end-to-end slice 검증 및 보완

### [A] mining.single_target.break_collect_verify.v1 — end-to-end 흐름 검증
- [x] CURRENT_SLICE.md / VISIBLE_BACKLOG.md 확인
- [x] ActionRegistry.applyDig() → DigController 진입 흐름 추적 완료
- [x] 인근 블록 탐색 (BlockPos.iterateOutwards) 확인 완료
- [x] navigation.startMovingTo → 2.5블록 이내 접근 (6.25 squaredDistance) 확인 완료
- [x] world.breakBlock(pos, true, companion) 호출 확인 완료
- [x] 드롭(ItemEntity) 수집 로직 (tryPickupPendingDrops → inventoryController.add) 확인 완료
- [x] truthful report (채굴 완료! 총 N블록 제거했어요) 플레이어 전송 확인 완료
- [x] 누락/버그 없음 — 전체 흐름 정상 구현 확인됨

### [B] 채굴 도구 없을 때 truthful abort 검증 및 보완
- [x] DigController에서 도구 없을 때 abort 로직 확인 (shouldAbortForMissingRequiredTool)
- [x] failDigTask 호출은 있으나 플레이어에게 한국어 메시지 없었음
- [x] koreanMissingToolMessage() 메서드 추가
- [x] 도구 abort 시점에 플레이어에게 한국어 메시지 전송 추가
  - "곡괭이가 없어서 채굴할 수 없어요" (기본)
  - "돌 곡괭이 이상이 없어서 채굴할 수 없어요" (tier 2)
  - "철 곡괭이 이상이 없어서 채굴할 수 없어요" (tier 3)
  - "다이아몬드 곡괭이 이상이 없어서 채굴할 수 없어요" (tier 4)
- [x] 테스트: koreanMissingToolMessage() 단위 테스트 추가

### [C] mining.requested_count.progress_truthful_stop.v1 — progress 카운터 정확성 검증
- [x] NEXT_SLICE_BUFFER.md 확인
- [x] blocksDiggedThisTask 카운터 확인 (line 255: 블록 제거 성공 시마다 ++)
- [x] requestedAmount 비교 로직 확인 (hasReachedRequestedAmount → failureProgress >= requestedAmount)
- [x] 완료 메시지 한국어 확인 (채굴 완료! 총 N블록 제거했어요)
- [x] 테스트: counter accuracy 단위 테스트 추가 (hasReachedRequestedAmount, summarizeCompletedDigTask)

### [D] SlotExtractor — 한국어 수량 파싱 edge case 보완
- [x] SlotExtractor.java 현재 구현 확인
- [x] "반 스택" / "반스택" → 32 추가 (반드시 "스택" 앞에 배치)
- [x] "가득" → 64 추가
- [x] "서너" → 3 추가
- [x] "두어" → 2 추가
- [x] "몇 개" / "몇개" / "몇 블록" / "몇블록" → 3 추가
- [x] 테스트: 각 패턴 단위 테스트 (SlotExtractorTest에 5개 테스트 추가)

### [E] 채굴/수집 전체 테스트 & 빌드 검증
- [x] `./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 통과
- [x] `./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel` 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] TASK_CODEX2.md Phase 8 항목 [A][B][C][D][E] 추가 및 [x] 처리
- [x] STATE.md CODEX2 Phase 8 완료 표시
- [x] PIPELINE_STATE.md 업데이트
