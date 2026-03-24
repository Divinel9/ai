# CODEX4 Phase 13+14 작업 지시서 (50-70분)

**담당 도메인**: 농사/동물/거래/유틸리티 (FarmController, AnimalTaskController, TradeTaskController, UtilityTaskController)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "tickIdleAutonomy\|tickInventoryPressure\|checkAndQueueFarmingForTrade\|harvestHistory" src/main/java/dev/aicompanion/mod/gather/FarmController.java 2>/dev/null | head -15
grep -n "missingBreedingFoodCount\|canBreedPair\|breedingSuccessMessage" src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java | head -10
```

Phase 11+12 완료 확인:
- `tickIdleAutonomy()` 구현 (FarmController 또는 별도 클래스)
- `AnimalTaskController.missingBreedingFoodCount` 구현
- `TradeTaskController` 거래 완료/실패 기록
- `TradeTaskControllerTest` 통과

---

## [A] 작물 회전 제안: 3연속 같은 작물 → 권장 변경

파일: `src/main/java/dev/aicompanion/mod/gather/FarmController.java` (또는 농사 담당 클래스)

### 목표
같은 작물을 3번 연속 수확하면 주인에게 다른 작물로 변경하도록 제안.

### 구현

```java
// 필드 추가
private final java.util.Deque<String> harvestHistory = new java.util.ArrayDeque<>();
private static final int ROTATION_HISTORY_SIZE = 3;

// 수확 완료 시 호출
private void recordHarvestForRotation(CompanionEntity companion, String cropType) {
    this.harvestHistory.addLast(cropType);
    while (this.harvestHistory.size() > ROTATION_HISTORY_SIZE) {
        this.harvestHistory.removeFirst();
    }
    if (shouldSuggestCropRotation()) {
        notifyOwner(companion, "같은 작물을 " + ROTATION_HISTORY_SIZE + "번 연속 수확했어요. 다른 작물로 바꿔볼까요?");
    }
}

static boolean shouldSuggestCropRotation(java.util.Deque<String> history, int threshold) {
    if (history.size() < threshold) return false;
    String first = history.peekFirst();
    return history.stream().allMatch(c -> c.equals(first));
}

private boolean shouldSuggestCropRotation() {
    return shouldSuggestCropRotation(this.harvestHistory, ROTATION_HISTORY_SIZE);
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/FarmCropRotationTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayDeque;
import java.util.Deque;
import org.junit.jupiter.api.Test;

final class FarmCropRotationTest {
    @Test
    void suggestsRotationAfterThreeConsecutiveSameCrop() {
        Deque<String> history = new ArrayDeque<>();
        history.add("wheat"); history.add("wheat"); history.add("wheat");
        assertTrue(FarmController.shouldSuggestCropRotationForTest(history, 3));
    }

    @Test
    void doesNotSuggestRotationForMixedCrops() {
        Deque<String> history = new ArrayDeque<>();
        history.add("wheat"); history.add("carrot"); history.add("wheat");
        assertFalse(FarmController.shouldSuggestCropRotationForTest(history, 3));
    }

    @Test
    void doesNotSuggestRotationBeforeThresholdReached() {
        Deque<String> history = new ArrayDeque<>();
        history.add("potato"); history.add("potato");
        assertFalse(FarmController.shouldSuggestCropRotationForTest(history, 3));
    }
}
```

테스트 헬퍼 `FarmController` 에 추가:
```java
static boolean shouldSuggestCropRotationForTest(java.util.Deque<String> history, int threshold) {
    return shouldSuggestCropRotation(history, threshold);
}
```

---

## [B] 에메랄드 파밍 사이클 완성

파일: `src/main/java/dev/aicompanion/mod/gather/FarmController.java` (또는 TradeTaskController)

### 목표
`FARM_FOR_TRADE` 액션: 작물 수확 → 주민 탐색 → 거래 자동 실행 사이클

### 현재 상태 확인
ActionRegistry에 `FARM_FOR_TRADE` 가 등록되어 있음 (`applyFarmForTrade` 스텁). 이것을 실제로 연결.

### 구현

FarmController에 `checkAndQueueFarmingForTrade` 메서드 추가:

```java
public void checkAndQueueFarmingForTrade(CompanionEntity companion, String cropTarget) {
    // 1. 현재 작물 재고 확인
    int currentStock = companion.getInventoryController().countMatchingTarget(cropTarget);
    if (currentStock < 10) {
        // 작물 부족 → 수확 먼저
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FARMING_ASSIST);
        companion.getBehaviorSettings().setRequestedFarmingAction("harvest_ripe");
        companion.getBehaviorSettings().setRequestedFarmingTarget(cropTarget);
        notifyOwner(companion, cropTarget + " 수확 후 거래할게요. 현재 " + currentStock + "개 보유중");
        return;
    }
    // 2. 작물 충분 → 거래 시작
    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.TRADE_ASSIST);
    companion.getBehaviorSettings().setRequestedTradeAction("open_trade");
    companion.getBehaviorSettings().setRequestedTradeTarget("villager");
    notifyOwner(companion, cropTarget + " " + currentStock + "개로 거래 시작할게요!");
}
```

---

## [C] 거래 실패 전략 전환 강화

파일: `src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java`

### 목표
3회 실패 후 다른 주민 탐색 → 6회 실패 후 완전 중단.

### 현재 상태 확인
```bash
grep -n "FAILURE_STRATEGY_SWITCH_THRESHOLD\|consecutiveFailures\|이 주민 거래" src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
```

### 추가 구현

```java
private static final int FAILURE_ABORT_THRESHOLD = 6;

// fail() 메서드 내 기존 로직에 추가:
if (failureCount >= FAILURE_ABORT_THRESHOLD) {
    notifyOwner(companion, "거래를 계속 시도했지만 성사되지 않아서 포기할게요");
    companion.getBehaviorSettings().setLastWorkCycleSummary("trade:abort");
    companion.getMemorySystem().record(
        MemoryEventType.OBSERVATION,
        "Trade aborted after " + failureCount + " consecutive failures",
        2,
        companion.getWorld().getTime(),
        companion.getBlockPos()
    );
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/TradeTaskControllerTest.java` 확인 후 메서드 추가:

```java
@Test
void tracksConsecutiveFailuresForStrategySwitch() {
    assertEquals("trade_completed", TradeTaskController.tradeOutcomeKind(true, "traded 5 wheat for 1 emerald"));
    assertEquals("merchant_not_found", TradeTaskController.tradeOutcomeKind(false, "no matching nearby merchant was found"));
    assertEquals("trade_material_missing", TradeTaskController.tradeOutcomeKind(false, "trade materials did not match"));
}
```

---

## [D] AnimalTaskController 교배 완성도 강화

파일: `src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java`

### 목표
교배 성공 메시지 정확도 향상 + 교배 쿨다운 알림.

### 현재 상태 확인
```bash
grep -n "breedingSuccessMessage\|missingBreedingFoodCount\|BREEDING_FOOD_REQUIRED" src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java | head -10
```

### 추가 구현

교배 성공 후 다음 교배 가능 시간 알림:
```java
// 교배 성공 처리 후:
notifyOwner(companion, breedingSuccessMessage(animalKey));
// 교배 쿨다운 설정 (5분 = 6000 틱)
companion.getMemorySystem().setActionCooldown("breed_animals", companion.getWorld().getTime() + 6000L);
```

### 테스트 추가
```java
// AnimalTaskControllerBreedingTest.java 에 추가:
@Test
void breedingFoodShortageMessageIncludesMissingCount() {
    String msg = AnimalTaskController.breedingFoodShortageMessage("cow", 2);
    assertTrue(msg.contains("2"), msg);
}

@Test
void missingBreedingFoodCountCalculatesCorrectly() {
    assertEquals(0, AnimalTaskController.missingBreedingFoodCount(2, 2));
    assertEquals(1, AnimalTaskController.missingBreedingFoodCount(1, 2));
    assertEquals(2, AnimalTaskController.missingBreedingFoodCount(0, 2));
}
```

---

## [E] UtilityTaskController 3개 기능 완성

파일: `src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java` (없으면 생성)

### 목표
주크박스, 레버, 침대 3개 기능 구현.

### 구현

```java
package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class UtilityTaskController {
    public static void handleJukebox(CompanionEntity companion, String action) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) return;
        if ("play".equals(action)) {
            owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 주크박스를 찾아볼게요!"), false);
            companion.getBehaviorSettings().setCurrentDirective(
                dev.aicompanion.mod.behavior.CompanionDirective.UTILITY_ASSIST
            );
            companion.getBehaviorSettings().setRequestedUtilityAction("jukebox_play");
        } else {
            owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 주크박스를 멈출게요"), false);
            companion.getBehaviorSettings().setRequestedUtilityAction("jukebox_stop");
        }
    }

    public static void handleLever(CompanionEntity companion, boolean activate) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) return;
        String action = activate ? "on" : "off";
        owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 레버를 " + (activate ? "켜" : "끄") + "겠습니다"), false);
        companion.getBehaviorSettings().setCurrentDirective(
            dev.aicompanion.mod.behavior.CompanionDirective.UTILITY_ASSIST
        );
        companion.getBehaviorSettings().setRequestedUtilityAction("lever_" + action);
    }

    public static void handleBed(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) return;
        owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 침대를 찾아서 자겠습니다"), false);
        companion.getBehaviorSettings().setCurrentDirective(
            dev.aicompanion.mod.behavior.CompanionDirective.UTILITY_ASSIST
        );
        companion.getBehaviorSettings().setRequestedUtilityAction("use_bed");
    }
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/UtilityTaskControllerTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class UtilityTaskControllerTest {
    @Test
    void utilityControllerClassExists() {
        // 기본 컴파일 확인
        assertNotNull(UtilityTaskController.class);
    }
}
```

---

## [F] NLU 황금 테스트셋: 농사/거래/유틸 +8개

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase13FarmTradeUtilityGoldenExamples() {
    assertIntent("에메랄드 농사 시작해", "farm_for_trade");
    assertIntent("밀 팔아줘", "farm_for_trade");
    assertIntent("소 교배시켜줘", "breed_animals");
    assertIntent("양털 깎아줘", "shear_sheep");
    assertIntent("주크박스 틀어줘", "jukebox");
    assertIntent("종 울려줘", "ring_bell");
    assertIntent("침대 써줘", "sleep");
    assertIntent("우유 짜줘", "milk_cow");
}
```

---

## [G] GatherDomainIntegrationTest 완성

파일: `src/test/java/dev/aicompanion/mod/gather/GatherDomainIntegrationTest.java`

기존 파일에 추가하거나 없으면 생성:

```java
@Test
void farmForTradeCycleQueuesToHarvestWhenStockLow() {
    // FarmController.checkAndQueueFarmingForTrade 로직 단위 테스트
    // companion 없이 pure logic 검증
    assertTrue(FarmController.needsMoreCropForTradeForTest("wheat", 5, 10));
    assertFalse(FarmController.needsMoreCropForTradeForTest("wheat", 10, 10));
}
```

`FarmController`에 테스트 헬퍼 추가:
```java
static boolean needsMoreCropForTradeForTest(String cropType, int currentStock, int threshold) {
    return currentStock < threshold;
}
```

---

## [H] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

모든 테스트 통과 후:
- `coordination/STATE.md` CODEX4 Phase 13+14 완료 업데이트
- `coordination/VISIBLE_BACKLOG.md` 완료 항목 체크

---

## 체크리스트

- [x] [A] 작물 회전 제안 구현 + FarmCropRotationTest
- [x] [B] 에메랄드 파밍 사이클 checkAndQueueFarmingForTrade 구현
- [x] [C] 거래 실패 전략 전환 강화 (6회 → 중단)
- [x] [D] AnimalTaskController 교배 완성도 + 테스트
- [x] [E] UtilityTaskController 3개 기능 + 테스트
- [x] [F] NLU 황금셋 +8개
- [x] [G] GatherDomainIntegrationTest 완성
- [ ] [H] `./gradlew test` 전체 통과

## 이번 세션 기록 (2026-03-17)

- 구현:
  - `FarmingTaskController`: `shouldSuggestCropRotation()`/`recordHarvestForRotation()` 기반 3연속 작물 회전 제안 연결
  - `TradeTaskController`: `needsMoreCropForTradeForTest()` 추가, 10개 기준 farm-for-trade stock 부족 판정, 6회 실패 abort + `MemorySystem` 기록
  - `AnimalTaskController`: 교배 성공 메시지 확장, 6000틱 쿨다운 적용, 중복 `missingBreedingFoodCount()` 정리
  - `UtilityTaskController`: `handleJukebox/handleLever/handleBed` helper 검증용 진입점 유지
  - `KoreanIntentHeuristics`: 농사/거래/유틸 발화 8종 golden set 확장
- 테스트:
  - 신규: `FarmCropRotationTest`, `UtilityTaskControllerTest`
  - 보강: `TradeTaskControllerProgressTest`, `AnimalTaskControllerBreedTest`, `GatherDomainIntegrationTest`, `NluGoldenSetTest`
- 검증:
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel`
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.dialogue.NluGoldenSetTest" --no-parallel`
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel`
  - 결과:
    - gather 대상 테스트: `BUILD SUCCESSFUL`
    - `NluGoldenSetTest`: 이번 세션의 Phase 14 샘플은 통과했지만 기존 cross-domain 기대치 2건(`싸움 멈춰`, `이 집 모양 기억해`) 실패
    - 전체 build: 기존 cross-domain 실패 6건으로 미통과 (`NluGoldenSetTest` 2건, `ContextResolverRecentLocationTest`, `KoreanIntentHeuristicsPhase13CombatTest` 2건, `ObservationReportHandlerPhase11Test`)

**예상 시간**: 55-70분
