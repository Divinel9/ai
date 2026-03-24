# CODEX4 Phase 11+12 지시서 — 자율행동/농업/거래 완성

> 예상 작업 시간: **50~70분**
> 소유 파일: `gather/FarmingTaskController.java`, `gather/AnimalTaskController.java`, `gather/TradeTaskController.java`, `gather/UtilityTaskController.java`
> CompanionBrain 수정 필요 시 `// TODO(CODEX4→LEAD)` 주석 요청

---

## Phase 11 체크리스트

### [A] 자율 작업 제안 시스템 `autonomy.self_initiated_task.v1`

**배경**: idle 상태에서 주변 상황을 분석하고 플레이어에게 작업을 제안하는 시스템.

- [x] `FarmingTaskController`에 `tickIdleAutonomy(CompanionEntity companion)` 메서드 추가
- [ ] 분석 항목 (우선순위 순):
  1. `companion.getPerceptionSnapshot().nearestCropPos()` 있음 → `"근처에 익은 작물이 있어요. 수확할까요?"`
  2. `snap.nearbyHazardBlocks() > 0 && snap.isNight()` → `"어두운 곳이 있어요. 횃불 놓을까요?"`
  3. `snap.nearestDroppedItemPos()` 있음 → `"바닥에 아이템이 있어요. 주울까요?"`
- [x] 제안 후 **60틱(3초) 대기** — 그 동안 같은 제안 반복 금지
- [x] 제안 쿨다운 필드: `private int idleSuggestCooldown`
- [x] 이 메서드가 `CompanionBrain.tick()`에서 호출되도록 TODO 주석:  
  `// TODO(CODEX4→LEAD): idle 상태일 때 FarmingTaskController.tickIdleAutonomy() 연결 필요`
- [x] **테스트** `FarmingTaskControllerIdleAutonomyTest` 신규:
  1. cropPos 있음 → 수확 제안 메시지 포함
  2. 쿨다운 중 → 제안 없음
  3. cropPos, hazard, droppedItem 모두 없음 → 제안 없음

### [B] 자율 인벤토리 정리 `autonomy.inventory_management.v1`

- [x] `UtilityTaskController`에 `tickInventoryPressure(CompanionEntity companion)` 추가
- [ ] 빈 슬롯 < 5 (85% 이상 찬 상태) 감지:
  → 주변 `nearestContainerPos()` 탐색
  → 컨테이너 있으면: 발화 `"인벤이 많이 찼어요. 광물을 상자에 넣고 올게요"` + 저장 작업 큐
  → 컨테이너 없으면: 발화 `"인벤이 가득 찬데 근처에 상자가 없어요"` + 플레이어에게 경고
- [ ] 저장 우선순위: 광물/원석 → 블록 (도구/무기/음식은 유지)
- [x] 이 메서드도 CompanionBrain TODO 주석 추가
- [x] **테스트** `UtilityTaskControllerInventoryTest` 신규:
  1. 빈 슬롯 3개 + 컨테이너 있음 → 저장 제안 발화
  2. 빈 슬롯 10개 → 작동 안 함
  3. 빈 슬롯 3개 + 컨테이너 없음 → 경고 발화

### [C] 에메랄드 자동 파밍 사이클 `trade.auto_emerald_farming.v1`

**배경**: 에메랄드 거래 시 재료(밀/당근 등) 없으면 직접 농사 지어서 채워야 함.

- [x] `TradeTaskController`에 `checkAndQueueFarmingForTrade(CompanionEntity companion, TradeOffer offer)` 추가:
  - 거래 재료(firstBuyItem) 부족 감지
  - 부족한 재료가 농업 작물이면 (wheat, carrot, potato, beetroot):  
    → `companion.getBehaviorSettings().queueTask("farm_for_trade", materialId, count)` 호출  
    → 발화: `"에메랄드 거래 재료가 부족해요. 밀 수확 먼저 할게요"`
  - 작물이 아니면: 기존 shortage 메시지
- [x] `FarmingTaskController`에 `"farm_for_trade"` 작업 타입 인식 + 완료 후 거래 재개 플래그
- [x] **테스트** `TradeTaskControllerFarmingCycleTest` 신규:
  1. 거래 재료가 wheat이고 인벤에 wheat 0개 → farm 큐잉
  2. 거래 재료가 emerald (비작물) → 기존 shortage 메시지
  3. 재료 충분 → farm 큐잉 없음

### [D] 작물 윤작 제안 `farm.crop_rotation.v1`

- [x] `FarmingTaskController`에 `analyzeFarmDiversity(CompanionEntity companion)` 추가:
  - 마지막 3번의 수확 작물 타입 확인 (필드에 기록)
  - 3번 연속 같은 작물이면 → 다른 작물 제안
  - `"밀만 계속 심었어요. 감자나 당근으로 바꿔볼까요?"`
- [x] `private Deque<String> harvestHistory` (최대 5개) 필드 추가
- [x] 수확 시마다 `harvestHistory.addLast(cropType)` 호출
- [x] **테스트** `FarmingTaskControllerCropRotationTest` 신규:
  1. 동일 작물 3번 → 윤작 제안
  2. 다양한 작물 → 제안 없음
  3. 이력 5개 이상 → 오래된 항목 삭제

### [E] Phase 11 테스트/빌드 통과
- [ ] `gather.*` 테스트 전체 통과
- [ ] `./gradlew build --no-parallel` 통과

---

## Phase 12 체크리스트

### [F] 연속 실패 전략 전환 고도화

**배경**: `consecutiveFailures` 필드 이미 있음. 전략 전환 액션이 없음.

- [x] `FarmingTaskController`에 `applyFailureStrategy(CompanionEntity companion)` 추가:
  - `consecutiveFailures >= 3` 이면:
    1. 현재 작업 타입 변경 (예: harvest → till_and_replant)
    2. anchor 위치 재설정 (주인 주변 다른 밭 탐색)
    3. 발화: `"계속 실패해요. 다른 방식으로 시도할게요"`
  - `consecutiveFailures >= 6` 이면 → abort + `"작업을 포기할게요. 다시 시켜줄래요?"`
- [x] `AnimalTaskController`에도 같은 패턴 적용 (`consecutiveFailures` 없으면 추가)
- [x] **테스트** `FarmingTaskControllerFailureStrategyTest` 신규:
  1. 실패 3번 → 전략 전환 발화
  2. 실패 6번 → abort 발화
  3. 성공 → 카운터 리셋

### [G] AnimalTaskController 번식 완성도 검증

- [x] `AnimalTaskController.tickBreedAnimals()` 확인/구현:
  - 같은 종 2마리 + 각자 먹이 아이템 있음 → 번식 가능 조건
  - 번식 가능 쌍 탐지 → 먹이 사용 → MC 번식 실행
  - 발화: `"소 2마리 번식 성공! 새끼가 곧 자랄 거예요"`
- [x] 새끼 성장 예상: 20분 (24000 틱) → 발화에 포함
- [x] 번식 불가 (먹이 없음) → `"먹이가 없어서 번식 못 해요. N개 필요해요"` 발화
- [x] **테스트** `AnimalTaskControllerBreedTest` 신규:
  1. 번식 가능 조건 감지 → true
  2. 먹이 없음 → false + 부족 메시지
  3. 번식 성공 후 `consecutiveFailures` 리셋

### [H] UtilityTaskController 3기능 검증

- [x] **주크박스**: `tickJukebox(companion)` — 인벤에 음반 있으면 주크박스 찾아 삽입, 없으면 `"음반이 없어요"` 발화
- [x] **레드스톤 레버**: `tickToggleRedstone(companion)` — 레버/버튼 찾아 인터랙션, 상태 변경 발화
- [x] **침대 사용**: `tickSleep(companion)` — 밤이면 침대 찾아 이동 + 수면 시도, 낮이면 `"지금은 낮이에요"` 발화
- [x] **테스트** `UtilityTaskControllerFunctionTest` 신규:
  1. 주크박스: 음반 없음 → 부족 메시지
  2. 레버 토글 → 상태 변경 발화
  3. 수면: 낮(ticks < 12000) → "지금은 낮이에요"
  4. 수면: 밤(ticks > 12000) → 수면 시도

### [I] gather 도메인 통합 시나리오 테스트 3종

`GatherDomainIntegrationTest` 신규:
1. **시나리오 1**: 에메랄드 거래 재료 wheat 부족 → farm_for_trade 큐잉 → 수확 완료 → 거래 재개
2. **시나리오 2**: idle + cropPos 있음 → 수확 제안 → 60틱 쿨다운 중 재발 없음
3. **시나리오 3**: 번식 시도 3번 실패 → 전략 전환 발화 → 6번 실패 → abort

### [J] Phase 12 테스트/빌드 통과
- [ ] 전체 테스트 통과 (`./gradlew test --no-parallel`)
- [ ] `./gradlew build --no-parallel` 통과
- [x] `coordination/VISIBLE_BACKLOG.md` H~M 항목 진행 표시

---

## 완료 후 처리
- [ ] 이 파일 체크리스트 [x] 처리
- [ ] `coordination/STATE.md` Phase 11, 12 완료 표시
- [x] `coordination/VISIBLE_BACKLOG.md` 업데이트

> 2026-03-17 CODEX4 메모:
> - 구현/테스트 파일 추가는 완료했지만 `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel` 및 `./gradlew build --no-parallel` 는 sandbox daemon socket 제한(`java.net.SocketException: Operation not permitted`)으로 재검증되지 않았습니다.
> - 그래서 Phase 11/12 전체 완료 마킹과 `STATE.md` 완료 표시만 보류합니다.
