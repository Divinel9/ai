# CODEX4 Phase 28 작업 지시서 (50-70분)

**담당 도메인**: 거래 (TradeTaskController) + 뇌 idle 완성 (CompanionBrain TODO)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙 (반드시 준수)

- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- **RegistryLexicon**에 한국어 구문 목록 추가 금지.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "shouldSeekOtherVillager\|tradeFailureStatus\|tickIdleAutonomy\|tickInventoryPressure" \
  src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java \
  src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java \
  src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java \
  src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java | head -20
```

Phase 24 완료 확인: `shouldSeekOtherVillager`, `tradeFailureStatus` static 메서드 존재.
CompanionBrain 110-111 라인의 TODO 확인.

---

## 작업 개요

Phase 24에서 만든 `shouldSeekOtherVillager` / `tradeFailureStatus`가 **TradeTaskController.tick() 실패 카운터와 연결되지 않았다**.
`CompanionBrain.java` 110-111 라인의 TODO 두 개도 방치된 상태다.
이번 Phase는 거래 실패 전략 전환 로직을 tick()에 end-to-end로 연결하고,
CompanionBrain의 idle 자동화 두 가지를 실제로 구현한다.

---

## [A] 파일 먼저 읽기

다음 파일을 전부 읽고 로직을 파악한 뒤 수정에 들어갈 것:

1. `src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java` — 전체
   - `tick()` 메서드에서 실패 카운터가 어떻게 증가하는지 찾아라
   - `findNearbyMerchant()` 호출 위치 확인
   - 현재 실패 카운터 필드명 확인 (예: `consecutiveFailures`, `failCount` 등)
2. `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java` — 전체
   - `tickIdleAutonomy()` 시그니처 및 내부 로직 확인
   - 60틱 쿨다운 필드 확인
3. `src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java` — 전체
   - `tickInventoryPressure()` 시그니처 및 내부 로직 확인
4. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — 전체
   - 110-111 라인 TODO 확인
   - `default` 분기 또는 `OBSERVE_WORLD` / `FOLLOW_PLAYER` 처리 경로 확인

---

## [B] TradeTaskController: 실패 카운터 → shouldSeekOtherVillager 연결

TradeTaskController의 `tick()` 내부에서 거래 실패가 발생하는 시점을 찾아,
실패 카운터가 증가한 직후 `shouldSeekOtherVillager`를 호출해 3회 이상이면 주민 전환 분기로 이동한다.

기존 실패 처리 로직 예시 (현재 코드에 맞게 수정):

```java
// tick() 내부 실패 처리 경로
this.consecutiveFailures++;
String status = tradeFailureStatus(this.consecutiveFailures);
if (status.equals("trade:seek_other_villager")) {
    // 다른 주민 탐색: findNearbyMerchant를 다시 호출, 현재 주민 제외
    this.currentMerchant = null;  // 현재 주민 초기화
    this.consecutiveFailures = 0; // 카운터 리셋
    notifyOwner(companion, "trade:seek_other_villager");
    return; // 이번 틱 종료, 다음 틱에서 새 주민 탐색 시작
} else {
    notifyOwner(companion, status); // "trade:retry:N"
}
```

`notifyOwner`가 없다면 기존 컨트롤러에서 owner에게 메시지 보내는 방식을 확인해 동일하게 사용.

---

## [C] CompanionBrain TODO 완성

`CompanionBrain.java` 110-111 라인의 두 TODO를 실제로 구현한다.

### C-1. idle 시 FarmingTaskController.tickIdleAutonomy() 호출

```java
// 기존 TODO (110번 라인):
// TODO(CODEX4→LEAD): idle 상태일 때 FarmingTaskController.tickIdleAutonomy() 연결 필요

// 수정: switch default 분기 또는 OBSERVE_WORLD/FOLLOW_PLAYER 분기 아래에 추가
case OBSERVE_WORLD, FOLLOW_PLAYER -> {
    // idle 자율 행동: 농사 제안
    this.farmingTaskController.tickIdleAutonomy(companion);
    // idle 자율 행동: 인벤토리 압박 처리
    this.utilityTaskController.tickInventoryPressure(companion);
}
```

`CompanionDirective.OBSERVE_WORLD`와 `FOLLOW_PLAYER` 둘 다 해당.
`tickIdleAutonomy`와 `tickInventoryPressure`가 각자 내부 쿨다운을 갖고 있으므로,
CompanionBrain에서는 단순히 매 틱 호출만 하면 된다.

### C-2. TODO 주석 제거

두 TODO 주석(110, 111라인)을 구현 후 삭제한다.

---

## [D] 테스트

파일: `src/test/java/dev/aicompanion/mod/gather/TradeFailureIntegrationTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class TradeFailureIntegrationTest {

    @Test
    void belowThresholdReturnsRetry() {
        assertEquals("trade:retry:0", TradeTaskController.tradeFailureStatus(0));
        assertEquals("trade:retry:1", TradeTaskController.tradeFailureStatus(1));
        assertEquals("trade:retry:2", TradeTaskController.tradeFailureStatus(2));
    }

    @Test
    void atThresholdSeeksOtherVillager() {
        assertEquals("trade:seek_other_villager", TradeTaskController.tradeFailureStatus(3));
    }

    @Test
    void aboveThresholdAlsoSeeks() {
        assertEquals("trade:seek_other_villager", TradeTaskController.tradeFailureStatus(10));
    }

    @Test
    void shouldSeekReturnsFalseBeforeThreshold() {
        assertFalse(TradeTaskController.shouldSeekOtherVillager(0));
        assertFalse(TradeTaskController.shouldSeekOtherVillager(2));
    }

    @Test
    void shouldSeekReturnsTrueAtThreshold() {
        assertTrue(TradeTaskController.shouldSeekOtherVillager(3));
        assertTrue(TradeTaskController.shouldSeekOtherVillager(5));
    }
}
```

파일: `src/test/java/dev/aicompanion/mod/ai/CompanionBrainIdleTest.java` (새로 생성)

```java
package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/**
 * CompanionBrain의 idle 자율 행동 연결 여부를 검증.
 * 실제 CompanionEntity가 필요하지 않도록 static 메서드 / 상태 코드 계약만 검증한다.
 */
final class CompanionBrainIdleTest {

    @Test
    void suppressObserveReportDuringCooldown() {
        // 기존 shouldSuppressAutonomousObserveReportForTest 검증
        assertTrue(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(50L, 100L));
        assertFalse(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(100L, 100L));
        assertFalse(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(200L, 100L));
    }

    @Test
    void observeCooldownEdgeCases() {
        // gameTime == cooldownUntilTick → 쿨다운 종료 (suppress하지 않음)
        assertFalse(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(100L, 100L));
        // gameTime < cooldownUntilTick → 아직 쿨다운 중
        assertTrue(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(99L, 100L));
    }
}
```

---

## [E] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX4 Phase 28 완료 업데이트.

---

## 체크리스트

- [x] [A] TradeTaskController.java / FarmingTaskController.java / UtilityTaskController.java / CompanionBrain.java 전체 파악
- [x] [B] TradeTaskController.tick() 실패 카운터에서 `tradeFailureStatus()` + `shouldSeekOtherVillager()` 호출 연결, 3회 이상 시 주민 전환 분기 동작
- [x] [C-1] CompanionBrain OBSERVE_WORLD/FOLLOW_PLAYER 분기에서 `tickIdleAutonomy()` + `tickInventoryPressure()` 호출 추가
- [x] [C-2] CompanionBrain 110-111 라인 TODO 주석 제거
- [x] [D] `TradeFailureIntegrationTest` 5개 + `CompanionBrainIdleTest` 2개 추가
- [ ] [E] 전체 빌드 통과

**예상 시간**: 50-70분
