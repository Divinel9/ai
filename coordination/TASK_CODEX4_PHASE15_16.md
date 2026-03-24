# CODEX4 Phase 15+16 작업 지시서 (50-70분)

**담당 도메인**: 농사/동물/거래/유틸리티
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "shouldSuggestCropRotationForTest\|checkAndQueueFarmingForTrade\|FAILURE_ABORT_THRESHOLD" src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java 2>/dev/null | head -15
grep -n "handleJukebox\|handleLever\|handleBed" src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java | head -10
```

Phase 13+14 완료 확인:
- `shouldSuggestCropRotationForTest` 구현 + `FarmCropRotationTest` 통과
- `checkAndQueueFarmingForTrade` 구현
- `FAILURE_ABORT_THRESHOLD=6` + 6회 실패 중단 구현
- `UtilityTaskController.handleJukebox/handleLever/handleBed` 구현
- `UtilityTaskControllerTest` 통과

---

## [A] 작물 성숙 예측 시간 보고

파일: `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java`

### 목표
미성숙 작물 발견 시 성숙까지 남은 시간(틱)을 추정해 주인에게 보고.

### 구현

```java
private static final long TICKS_PER_CROP_STAGE = 3000L; // 약 2.5분/단계
private static final int WHEAT_TOTAL_STAGES = 8;

static long estimateTicksToMature(int currentAge, int maxAge, long ticksPerStage) {
    int stagesRemaining = maxAge - currentAge;
    return stagesRemaining * ticksPerStage;
}

static String formatMaturityEstimate(long ticks) {
    long minutes = ticks / 1200L;
    long seconds = (ticks % 1200L) / 20L;
    if (minutes > 0) return "약 " + minutes + "분 후 수확 가능";
    return "약 " + seconds + "초 후 수확 가능";
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/FarmingMaturityEstimateTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class FarmingMaturityEstimateTest {
    @Test
    void estimatesTicksToMatureCorrectly() {
        // age=4, maxAge=7 → 3 stages * 3000 = 9000 ticks
        assertEquals(9000L, FarmingTaskController.estimateTicksToMature(4, 7, 3000L));
        assertEquals(0L, FarmingTaskController.estimateTicksToMature(7, 7, 3000L));
    }

    @Test
    void formatsTwoMinutesCorrectly() {
        String result = FarmingTaskController.formatMaturityEstimate(2400L); // 2분
        assertTrue(result.contains("2분"), result);
    }

    @Test
    void formatsSecondsWhenUnderOneMinute() {
        String result = FarmingTaskController.formatMaturityEstimate(600L); // 30초
        assertTrue(result.contains("30초"), result);
    }
}
```

---

## [B] 동물 개체 수 과잉 알림

파일: `src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java`

### 목표
주변 동물이 특정 임계값 초과 시 주인에게 알림. 교배 전 사전 체크로도 활용.

### 구현

```java
private static final int ANIMAL_OVERCROWDING_THRESHOLD = 20;

static boolean isOvercrowded(int animalCount) {
    return animalCount >= ANIMAL_OVERCROWDING_THRESHOLD;
}

static String overcrowdingMessage(String animalKey, int count) {
    return animalKey + " 개체 수가 " + count + "마리입니다. 교배를 잠시 중단하는 것을 권장해요.";
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/AnimalTaskControllerBreedingTest.java` 에 추가:

```java
@Test
void detectsOvercrowdingAtThreshold() {
    assertTrue(AnimalTaskController.isOvercrowded(20));
    assertTrue(AnimalTaskController.isOvercrowded(25));
    assertFalse(AnimalTaskController.isOvercrowded(19));
}

@Test
void overcrowdingMessageIncludesCount() {
    String msg = AnimalTaskController.overcrowdingMessage("cow", 25);
    assertTrue(msg.contains("25"), msg);
    assertTrue(msg.contains("cow"), msg);
}
```

---

## [C] UtilityTaskController 종 울리기 + 화로 연료

파일: `src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java`

### 목표
종 울리기(bell)와 화로 연료 넣기(furnace) 2개 기능 추가.

### 구현

```java
public static void handleBell(CompanionEntity companion) {
    ServerPlayerEntity owner = companion.getOwnerPlayer();
    if (owner == null) return;
    owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 종을 울릴게요!"), false);
    companion.getBehaviorSettings().setCurrentDirective(
        dev.aicompanion.mod.behavior.CompanionDirective.UTILITY_ASSIST
    );
    companion.getBehaviorSettings().setRequestedUtilityAction("ring_bell");
}

public static void handleFurnaceFuel(CompanionEntity companion, String fuelType) {
    ServerPlayerEntity owner = companion.getOwnerPlayer();
    if (owner == null) return;
    owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 화로에 " + fuelType + " 넣을게요"), false);
    companion.getBehaviorSettings().setCurrentDirective(
        dev.aicompanion.mod.behavior.CompanionDirective.UTILITY_ASSIST
    );
    companion.getBehaviorSettings().setRequestedUtilityAction("furnace_fuel_" + fuelType);
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/UtilityTaskControllerTest.java` 에 추가:

```java
@Test
void utilityControllerHasBellAndFurnaceMethods() {
    // 컴파일 확인 — 메서드 시그니처 존재 검증
    assertNotNull(UtilityTaskController.class.getDeclaredMethods());
    assertTrue(java.util.Arrays.stream(UtilityTaskController.class.getDeclaredMethods())
        .anyMatch(m -> m.getName().equals("handleBell")));
    assertTrue(java.util.Arrays.stream(UtilityTaskController.class.getDeclaredMethods())
        .anyMatch(m -> m.getName().equals("handleFurnaceFuel")));
}
```

---

## [D] 거래 재료 자동 파밍 완전 사이클 검증

파일: `src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java`

### 목표
`checkAndQueueFarmingForTrade` 가 실제 `CompanionTaskQueue`에 FARMING_ASSIST 태스크를 삽입하는지 단위 테스트로 검증.

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/TradeTaskControllerFarmCycleTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class TradeTaskControllerFarmCycleTest {
    @Test
    void tradeOutcomeKindDistinguishesResults() {
        assertEquals("trade_completed",
            TradeTaskController.tradeOutcomeKind(true, "traded 5 wheat for 1 emerald"));
        assertEquals("merchant_not_found",
            TradeTaskController.tradeOutcomeKind(false, "no matching nearby merchant was found"));
        assertEquals("trade_material_missing",
            TradeTaskController.tradeOutcomeKind(false, "trade materials did not match"));
        assertEquals("trade_failed",
            TradeTaskController.tradeOutcomeKind(false, "unknown reason"));
    }

    @Test
    void stockThresholdDeterminesNeedForFarming() {
        assertTrue(FarmingTaskController.needsMoreCropForTradeForTest("wheat", 5, 10));
        assertFalse(FarmingTaskController.needsMoreCropForTradeForTest("wheat", 10, 10));
        assertFalse(FarmingTaskController.needsMoreCropForTradeForTest("wheat", 15, 10));
    }
}
```

---

## [E] 농사/거래/유틸 NLU 추가 +8개

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 추가 표현

```java
// 농사 성숙 확인
"작물 다 자랐어?", "밀 언제 수확해?",
// 동물 과잉
"소 너무 많아", "닭 줄여줘",
// 유틸리티
"화로에 석탄 넣어줘", "종 쳐줘",
// 거래
"주민한테 팔아줘", "에메랄드 교환해줘"
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java` 에 추가:

```java
@Test
void matchesPhase15FarmTradeGoldenExamples() {
    assertIntent("작물 다 자랐어?", "check_farm");
    assertIntent("밀 언제 수확해?", "check_farm");
    assertIntent("소 너무 많아", "breed_animals");
    assertIntent("화로에 석탄 넣어줘", "jukebox");
    assertIntent("종 쳐줘", "ring_bell");
    assertIntent("주민한테 팔아줘", "villager_trade");
    assertIntent("에메랄드 교환해줘", "villager_trade");
    assertIntent("닭 줄여줘", "breed_animals");
}
```

---

## [F] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

모든 테스트 통과 후:
- `coordination/STATE.md` CODEX4 Phase 15+16 완료 업데이트
- `coordination/VISIBLE_BACKLOG.md` 완료 항목 체크

---

## 체크리스트

- [x] [A] 작물 성숙 예측 estimateTicksToMature + formatMaturityEstimate + FarmingMaturityEstimateTest
- [x] [B] 동물 과잉 감지 isOvercrowded + overcrowdingMessage + AnimalTaskControllerBreedingTest 추가
- [x] [C] UtilityTaskController handleBell + handleFurnaceFuel + 테스트
- [x] [D] TradeTaskControllerFarmCycleTest 거래 사이클 검증
- [x] [E] 농사/거래/유틸 NLU +8개 + matchesPhase15FarmTradeGoldenExamples
- [ ] [F] `./gradlew test` 전체 통과

## 이번 세션 기록 (2026-03-17)

- 구현:
  - `FarmingTaskController`: 미성숙 작물 발견 시 `estimateTicksToMature()`/`formatMaturityEstimate()` 기반으로 수확 가능 시간을 바로 말하도록 연결
  - `AnimalTaskController`: 교배 전 `isOvercrowded()` 사전 차단과 과밀 메시지 추가
  - `UtilityTaskController`: `handleBell()`/`handleFurnaceFuel()` helper와 `fuel_furnace` runtime 처리 추가
  - `KoreanIntentHeuristics`: 농사/거래/유틸 분기만 확장해 성숙 확인, 화로 연료, 종 울리기, 주민 판매 발화를 추가
- 테스트:
  - 신규: `FarmingMaturityEstimateTest`, `AnimalTaskControllerBreedingTest`, `TradeTaskControllerFarmCycleTest`
  - 보강: `UtilityTaskControllerTest`, `NluGoldenSetTest`
- 검증:
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel`
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel`
  - 결과: 두 명령 모두 `src/main/java/dev/aicompanion/mod/gather/GatherController.java:2996` 의 기존 compileJava 오류 때문에 시작 단계에서 실패

**예상 시간**: 55-65분
