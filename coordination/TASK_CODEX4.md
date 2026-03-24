# CODEX4 지시서 — 탐색/자율/채집 도메인 (Phase 8)

## 세션 시작 루틴
1. `coordination/STATE.md` 읽기 → 현재 단계 확인
2. 이 파일의 체크리스트 확인 → 미완료 항목부터 시작
3. `coordination/VISIBLE_BACKLOG.md` 읽기 → 우선순위 확인

---

## 소유 파일
- `src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java`
- `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java`
- `src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java`
- `src/test/java/dev/aicompanion/mod/gather/` (새 테스트 파일)

---

## 작업 전 반드시 읽을 파일
1. `coordination/STATE.md`
2. `coordination/VISIBLE_BACKLOG.md`
3. `src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java`
4. `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java`
5. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — applyGather(), applyMove() 부분
6. `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java` — explore/gather 분기

---

## Phase 8 작업 목록

### [A] explore.directed_move_status_truthful.v1 — 탐색/이동 검증 ★최우선
- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — applyMoveTo(), applyExplore() 메서드
  2. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — EXPLORE_WORLD, MOVE_TO directive 처리 부분
  3. `src/main/java/dev/aicompanion/mod/agent/tool/impl/MoveToTool.java` — 구현 확인

- [x] 구현 목표:
  - "저기 가줘", "북쪽으로 10블록 이동해", "저쪽 탐색해줘" 발화 → 실제 이동 시작 확인
  - KoreanIntentHeuristics: "저쪽 가줘", "주변 둘러봐", "저쪽으로 이동해", "북쪽으로 가줘", "그쪽으로 이동해" → EXPLORE_AREA 라우팅 추가 완료

- [x] 테스트:
  - KoreanIntentHeuristicsPhase8Test: 탐색 발화 3종 커버

---

### [B] autonomy.idle_help_near_owner.safe_only.v1 — 자율 보조행동
- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — OBSERVE_WORLD directive tick 처리
  2. `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java` — tickAutonomousObservation()
  3. `src/main/java/dev/aicompanion/mod/gather/GatherController.java` — 아이템 픽업 로직

- [x] 구현 목표:
  - "알아서 해줘", "자유롭게 해", "혼자 있어", "네 마음대로 해", "잠시 쉬어" → OBSERVE_WORLD 라우팅 추가 완료
  - KoreanIntentHeuristics에 idle_autonomous 분기 추가

- [x] 테스트:
  - KoreanIntentHeuristicsPhase8Test: 알아서 해줘/자유롭게 해/혼자 있어 → OBSERVE_WORLD 커버

---

### [C] gather.food_or_crop.basic_cycle.v1 — 작물 수확 사이클 검증
- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java` — 전체
  2. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — applyFarm() 메서드

- [x] 확인 목표:
  - FarmingTaskController: CropBlock.isMature() 감지 → getDroppedStacks → breakBlock(false) → inventoryController.add() 흐름 확인 완료
  - "수확해줘", "작물 거둬", "밭 정리해줘", "익은 거 따줘" → FARM/HARVEST_RIPE_CROPS 라우팅 추가 완료
  - 수확 완료 후 "밀 N개 수확했어요" 플레이어 채팅 전송 추가 완료

- [x] 문제 발견 및 수정:
  - 수확 완료 메시지 누락 → FarmingTaskController.tickHarvestRipe()에 sendMessage 추가 및 koreanCropName() 헬퍼 추가

- [x] 테스트:
  - FarmingTaskControllerTest: koreanCropName 매핑, didVerifyHarvestResult null 케이스 7개 테스트 통과

---

### [D] AnimalTaskController 검증 — 동물 사냥/도살 end-to-end
- [ ] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java` — 전체
  2. `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java` — applyHunt() 메서드 (있으면)

- [x] 확인 목표:
  - AnimalTaskController: feed/breed/shear/milk/tame 흐름 검증 완료
  - "사냥해줘", "잡아와", "고기 구해" → animalInteractIntent(kill subaction) → ANIMAL_INTERACT → applyAnimalInteract("kill") → COMBAT_SUPPORT 위임
  - KoreanIntentHeuristics: animalInteractIntent 내 "사냥", "hunt", "먹을 것 구해", "고기 구해" → kill subaction 처리 추가

- [x] 문제 발견 시 수정:
  - 사냥/동물 kill 발화 라우팅 추가 완료
  - animalInteractIntent 내 hunt/사냥 키워드 → "kill" subaction 분기 추가

- [x] 테스트:
  - AnimalTaskControllerPhase8Test: null 체크 + milkCow 5개 테스트 통과
  - KoreanIntentHeuristicsPhase8Test: 사냥해줘/고기 구해 → ANIMAL_INTERACT kill 커버

---

### [E] KoreanIntentHeuristics — 탐색/자율/채집 발화 변형 추가
- [x] 작업 전 읽을 파일:
  1. `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java` — explore/gather 분기 전체

- [x] 추가한 발화 변형 (기존 삭제 없음, append만):
  - explore/move: "저쪽 가줘", "거기 탐색해줘", "거기 탐색해", "주변 둘러봐", "저쪽으로 이동해", "북쪽으로 가줘", "그쪽으로 이동해"
  - gather/crop: "작물 거둬", "밭 정리해줘", "밭 정리해", "익은 거 따줘", "먹을 거 모아"
  - autonomy/idle: "알아서 해줘", "자유롭게 해", "혼자 있어", "네 마음대로 해", "잠시 쉬어"
  - hunting: "사냥해줘", "잡아와", "먹을 것 구해와", "고기 구해", "저 동물 잡아"

- [x] 테스트:
  - KoreanIntentHeuristicsPhase8Test: 12개 단위 테스트 (탐색 3개, 수확 4개, 자율 3개, 사냥 2개) 모두 통과

---

## Phase 8 검증
- [x] `./gradlew test --no-parallel` 관련 테스트 통과
- [x] `./gradlew build --no-parallel` 통과
- [x] 이 파일 체크리스트 [x] 처리
- [x] `coordination/STATE.md` CODEX4 Phase 8 완료 표시

## 검증 명령
```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel
```

---

## 완료 후 할 일
1. 이 파일 체크리스트 [x] 처리
2. `coordination/STATE.md` CODEX4 Phase 8 완료 표시
3. 자율 보조행동 로직이 CompanionBrain에 추가되면 팀장에게 알릴 것 (`// TODO(CODEX4→LEAD): autonomy tick CompanionBrain 위치 확인`)
