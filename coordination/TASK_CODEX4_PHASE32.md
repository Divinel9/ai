# CODEX4 Phase 32 작업 지시서 (60-90분)

**담당 도메인**: 농사 (FarmingTaskController) + 거래 (TradeTaskController) + 자율 행동 (CompanionBrain)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙

- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "tickIdleAutonomy\|farm_for_trade\|FARM_FOR_TRADE_THRESHOLD\|suggestRotationCrop\|shouldSeekOtherVillager" \
  src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java \
  src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java | head -15
```

Phase 28 완료 확인: `tickIdleAutonomy`, `tickInventoryPressure`, `shouldSeekOtherVillager` 런타임 연결 완료.

---

## 작업 목표

현재 에메랄드 파밍 사이클은 플레이어가 명시적으로 `"에메랄드 농사 시작해"`라고 지시해야만 시작된다.
**자율적으로** 밀을 충분히 모으면 거래를 시작하고, 거래가 끝나면 다시 농사로 돌아오는
완전 자동화 사이클을 구현해야 한다.

### 요구사항

**1. FarmingTaskController: 밀 재고 임계값 달성 시 자동 신호 발송**

`FARM_FOR_TRADE_THRESHOLD`(기본 10) 이상의 밀이 인벤토리에 있을 때,
tickIdleAutonomy() 또는 harvest 완료 직후에 사이클 준비 완료 신호를 남긴다:

```java
/**
 * 현재 인벤토리에서 밀(wheat) 수량을 반환.
 * InventoryController를 통해 조회한다.
 */
static int countWheatInInventory(InventoryController inv) { ... }

/**
 * 에메랄드 파밍 사이클 시작 준비가 됐는지 판단.
 * 밀 수량이 FARM_FOR_TRADE_THRESHOLD 이상이면 true.
 */
static boolean isReadyForEmeraldCycle(int wheatCount) {
    return wheatCount >= FARM_FOR_TRADE_THRESHOLD;
}
```

수확 완료 후 위 조건이 충족되면:
```java
companion.getBehaviorSettings().setLastWorkCycleSummary("farm:ready_for_trade:" + wheatCount);
```

**2. CompanionBrain: idle 시 farm:ready_for_trade 감지 → 자동 거래 시작**

CompanionBrain의 idle 분기(`OBSERVE_WORLD` / `FOLLOW_PLAYER`)에서,
`getLastWorkCycleSummary()`가 `"farm:ready_for_trade:"` 접두사로 시작하면
`TRADE_ASSIST` directive로 자동 전환하는 로직을 추가하라:

```java
// idle 분기에서
String lastSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
if (lastSummary != null && lastSummary.startsWith("farm:ready_for_trade:")) {
    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.TRADE_ASSIST);
    companion.getBehaviorSettings().setRequestedTradeAction("open_trade");
    companion.getBehaviorSettings().setLastWorkCycleSummary(""); // 중복 트리거 방지
}
```

**3. TradeTaskController: 거래 완료 후 FARMING_ASSIST로 복귀**

`TradeTaskController`에서 거래가 성공적으로 완료됐을 때,
`FARMING_ASSIST` directive로 자동 복귀하는 신호를 남긴다:

```java
// 거래 완료 시
companion.getBehaviorSettings().setLastWorkCycleSummary("trade:cycle_complete:emerald");
companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FARMING_ASSIST);
```

**4. CompanionBrain: trade:cycle_complete 감지 → FARMING_ASSIST 복귀 확인**

위 3번의 신호가 실제로 CompanionBrain idle에서 감지되어
FARMING_ASSIST로 되돌아오는지 확인하는 로직이 있는지 점검하고 없으면 추가한다.
(`setCurrentDirective`를 TradeTaskController가 직접 호출하면 이 단계는 생략 가능.)

**5. 사이클 루프 방지**

- 밀 재고 충분 → 거래 시작 → 밀 소비 → 다시 농사 → 재고 충분 → 거래 반복
- 이 무한 루프는 정상 동작이지만, 같은 틱에 여러 번 트리거되는 것은 방지해야 한다.
- `setLastWorkCycleSummary("")` 초기화로 중복 트리거를 방지한다.

**6. 기존 호환성**

다음 기존 테스트들이 모두 통과해야 한다:
- `TradeFailureIntegrationTest`
- `AnimalBreedCooldownTest`
- `FarmingCropRotationSuggestTest`
- `FarmingTaskControllerCropRotationTest`

---

## 구현 범위

다음 파일들을 전부 읽고 직접 설계하라:

1. `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java` — **전체** (tickIdleAutonomy, tickHarvestRipe, FARM_FOR_TRADE_THRESHOLD)
2. `src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java` — **전체** (거래 완료 경로, verifyTradeExecuted)
3. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — idle 분기 (OBSERVE_WORLD/FOLLOW_PLAYER 케이스)
4. `src/main/java/dev/aicompanion/mod/gather/InventoryController.java` — wheat 조회 방법 파악
5. `src/main/java/dev/aicompanion/mod/behavior/CompanionBehaviorSettings.java` — `getLastWorkCycleSummary`, `setCurrentDirective` 시그니처 확인

---

## 테스트

파일: `src/test/java/dev/aicompanion/mod/gather/EmeraldFarmingCycleTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class EmeraldFarmingCycleTest {

    // 1. 밀 10개 → isReadyForEmeraldCycle = true
    @Test void tenWheatIsReady() {
        assertTrue(FarmingTaskController.isReadyForEmeraldCycle(10));
    }

    // 2. 밀 9개 → isReadyForEmeraldCycle = false
    @Test void nineWheatNotReady() {
        assertFalse(FarmingTaskController.isReadyForEmeraldCycle(9));
    }

    // 3. 밀 0개 → false
    @Test void zeroWheatNotReady() {
        assertFalse(FarmingTaskController.isReadyForEmeraldCycle(0));
    }

    // 4. 밀 100개 → true (임계값 이상은 모두 true)
    @Test void largeSurplusIsReady() {
        assertTrue(FarmingTaskController.isReadyForEmeraldCycle(100));
    }

    // 5. ready_for_trade 상태 코드 형식 검증
    @Test void readyStatusCodeFormat() {
        int wheat = 15;
        String status = "farm:ready_for_trade:" + wheat;
        assertTrue(status.startsWith("farm:ready_for_trade:"));
        assertTrue(status.endsWith("15"));
    }

    // 6. cycle_complete 상태 코드 형식 검증
    @Test void cycleCompleteStatusCode() {
        String status = "trade:cycle_complete:emerald";
        assertTrue(status.startsWith("trade:cycle_complete:"));
    }

    // 7. idle 트리거 감지 로직: farm:ready_for_trade: 접두사
    @Test void idleTriggerDetectsReadyPrefix() {
        String summary = "farm:ready_for_trade:12";
        assertTrue(summary.startsWith("farm:ready_for_trade:"));
    }

    // 8. idle 트리거 비감지: 다른 접두사
    @Test void idleTriggerIgnoresOtherSummaries() {
        String summary = "combat:complete:most=zombie";
        assertFalse(summary.startsWith("farm:ready_for_trade:"));
    }

    // 9. 빈 문자열은 트리거 안 됨
    @Test void emptyStringNotTrigger() {
        assertFalse("".startsWith("farm:ready_for_trade:"));
    }

    // 10. 이미 존재하는 suggestRotationCrop이 여전히 동작 (Phase 19 계약)
    @Test void suggestRotationCropStillWorks() {
        // 기존 Phase 19 헬퍼 회귀
        String next = FarmingTaskController.suggestRotationCrop("wheat");
        assertNotNull(next);
        assertFalse(next.isEmpty());
        assertNotEquals("wheat", next); // 같은 작물을 추천하지 않아야 함
    }

    // 11. isReadyForEmeraldCycle과 suggestRotationCrop은 독립적으로 동작
    @Test void cycleReadinessAndRotationAreIndependent() {
        assertTrue(FarmingTaskController.isReadyForEmeraldCycle(10));
        String rotation = FarmingTaskController.suggestRotationCrop("carrot");
        assertNotNull(rotation);
    }

    // 12. 중복 트리거 방지: 상태 초기화 후 빈 문자열 확인
    @Test void clearedSummaryDoesNotTrigger() {
        String cleared = "";
        assertFalse(cleared.startsWith("farm:ready_for_trade:"));
    }
}
```

---

## 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

기존 테스트 전부 + 새 테스트 12개 통과.
`coordination/STATE.md` CODEX4 Phase 32 완료 업데이트.

---

## 체크리스트

- [x] FarmingTaskController.java 전체 + TradeTaskController.java 전체 + CompanionBrain.java 읽기
- [x] `FarmingTaskController.isReadyForEmeraldCycle(int)` 추가
- [x] `FarmingTaskController.countWheatInInventory(InventoryController)` 추가
- [x] 수확 완료 후 밀 임계값 달성 시 `"farm:ready_for_trade:N"` 상태 코드 기록
- [x] CompanionBrain idle 분기에서 `farm:ready_for_trade:` 감지 → TRADE_ASSIST 전환
- [x] TradeTaskController 거래 완료 후 `"trade:cycle_complete:emerald"` 기록 + FARMING_ASSIST 복귀
- [x] 중복 트리거 방지: 감지 후 summary 초기화
- [x] `EmeraldFarmingCycleTest` 12개 추가
- [x] 기존 Farm/Trade/Animal 테스트 회귀 표면 유지
- [ ] 전체 빌드 통과

**예상 시간**: 60-90분
