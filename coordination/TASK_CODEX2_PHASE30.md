# CODEX2 Phase 30 작업 지시서 (60-90분)

**담당 도메인**: 채굴 (DigController) + 수집 (GatherController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙

- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "isAlmostFull\|ALMOST_FULL\|inventoryFull\|pauseForStorage\|resumeAfterStorage" \
  src/main/java/dev/aicompanion/mod/build/DigController.java \
  src/main/java/dev/aicompanion/mod/gather/InventoryController.java | head -15
```

Phase 26 완료 확인: `inferForwardHazard`, `shouldAbortAdvance` 런타임 연결 완료.

---

## 작업 목표

현재 DigController는 인벤토리가 꽉 차면 작업을 중단(abort)하고 끝낸다.
그러나 실제로는 **중단 → 인벤토리 정리 → 재개**가 되어야 한다.

### 요구사항

**1. 인벤토리 압박 감지**

DigController의 `tick()` 루프 안에서, 채굴 진행 중 인벤토리가 일정 수준 이상 차면
작업을 일시 중단(abort가 아님)해야 한다.

`InventoryController`에 다음 헬퍼가 없다면 추가하라:

```java
/**
 * 인벤토리 사용률이 임계값(기본 80%) 이상이면 true.
 * emptySlots는 companion 인벤토리의 빈 슬롯 수,
 * totalSlots는 전체 슬롯 수 (기본 36).
 */
static boolean isInventoryPressured(int emptySlots, int totalSlots) {
    if (totalSlots <= 0) return false;
    return (double)(totalSlots - emptySlots) / totalSlots >= 0.80D;
}
```

**2. 채굴 일시 중단 상태 도입**

DigController 필드에 채굴 일시 중단 상태를 추적하는 필드를 추가하라:

```java
private boolean pausedForInventory = false;
private BlockPos pausedDigPosition = null;   // 중단 시점의 채굴 위치
private int pausedRequestedCount = 0;         // 남은 목표 수량
```

**3. 일시 중단 → 아이템 저장 → 재개 흐름**

`tick()` 내에서 아래 흐름을 구현하라:

1. 인벤토리 압박 감지 → `pausedForInventory = true` 설정, 현재 위치/목표 저장
2. `dig:paused:inventory_full` 상태 코드 알림
3. `pausedForInventory == true`인 동안: `InventoryController`의 `isAlmostFull()` 또는 유사 메서드로 압박이 해소됐는지 확인
4. 압박 해소(빈 슬롯 30%+ 회복) 시: `pausedForInventory = false`, 채굴 재개
5. 만약 200틱 이내에 압박이 해소되지 않으면 `dig:abort:inventory_timeout` 상태 코드 후 완전 중단

**4. 기존 완전 중단(abort) 경로와 분리**

기존에 `isAlmostFull()` 조건으로 바로 abort하던 경로가 있다면, 이를 위 일시 중단 흐름으로 교체하라.
(기존 테스트에서 abort를 기대하는 게 있다면 그 기대값도 함께 수정해야 한다.)

**5. 기존 동작 호환성**

- 기존 `DigControllerProgressTest`, `DigControllerVeinTest`, `DigControllerHazardInferTest`, `DigControllerHazardIntegrationTest` 가 모두 통과해야 한다.
- `GatherControllerPickupDedupeIntegrationTest`도 여전히 통과해야 한다.

---

## 구현 범위

다음 파일과 메서드들을 전부 읽고 설계하라:

1. `src/main/java/dev/aicompanion/mod/build/DigController.java` — **전체** (특히 tick(), abort 경로, isAlmostFull 호출 위치)
2. `src/main/java/dev/aicompanion/mod/gather/InventoryController.java` — **전체** (isAlmostFull, summary, emptySlots 관련)
3. `src/main/java/dev/aicompanion/mod/gather/GatherController.java` — inventory full 처리 경로 파악

---

## 테스트

파일: `src/test/java/dev/aicompanion/mod/build/DigControllerInventoryPauseTest.java` (새로 생성)

최소 12개의 테스트를 작성하라. 반드시 포함해야 하는 케이스:

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class DigControllerInventoryPauseTest {

    // InventoryController.isInventoryPressured 단위 테스트

    // 1. 80% 이상 채워지면 pressured = true
    @Test void pressuredAt80Percent() {
        assertTrue(InventoryController.isInventoryPressured(7, 36));  // 29/36 = 80.5%
    }

    // 2. 79% 이하이면 pressured = false
    @Test void notPressuredBelow80Percent() {
        assertFalse(InventoryController.isInventoryPressured(8, 36)); // 28/36 = 77.7%
    }

    // 3. 완전히 빈 인벤토리는 pressured = false
    @Test void emptyInventoryNotPressured() {
        assertFalse(InventoryController.isInventoryPressured(36, 36));
    }

    // 4. 완전히 꽉 찬 인벤토리는 pressured = true
    @Test void fullInventoryPressured() {
        assertTrue(InventoryController.isInventoryPressured(0, 36));
    }

    // 5. totalSlots = 0이면 pressured = false (divide-by-zero 방어)
    @Test void zeroTotalSlotsNotPressured() {
        assertFalse(InventoryController.isInventoryPressured(0, 0));
    }

    // 6. 정확히 80% (emptySlots = totalSlots * 0.20)이면 pressured = true
    @Test void exactlyAt80PercentThreshold() {
        assertTrue(InventoryController.isInventoryPressured(4, 20)); // 16/20 = 80%
    }

    // DigController 상태 필드 단위 테스트

    // 7. pausedForInventory 기본값은 false
    @Test void defaultPausedStateIsFalse() {
        DigController dc = new DigController(null);
        assertFalse(dc.isPausedForInventory());
    }

    // 8. pauseForInventory 호출 후 상태 확인
    @Test void pauseSetsPausedState() {
        DigController dc = new DigController(null);
        dc.pauseForInventory(new net.minecraft.util.math.BlockPos(0, 64, 0), 5);
        assertTrue(dc.isPausedForInventory());
    }

    // 9. resumeFromInventoryPause 후 상태 해제
    @Test void resumeClearsPausedState() {
        DigController dc = new DigController(null);
        dc.pauseForInventory(new net.minecraft.util.math.BlockPos(0, 64, 0), 5);
        dc.resumeFromInventoryPause();
        assertFalse(dc.isPausedForInventory());
    }

    // 10. 압박 해소 조건: 빈 슬롯이 전체의 30% 이상
    @Test void pressureRelievedWhenThirtyPercentFree() {
        // 36슬롯에서 11개 비어있으면 30.5% → 해소됨
        assertFalse(InventoryController.isInventoryPressured(11, 36));
    }

    // 11. pause 시 위치 저장 확인
    @Test void pauseSavesPosition() {
        DigController dc = new DigController(null);
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(10, 64, 20);
        dc.pauseForInventory(pos, 8);
        assertEquals(pos, dc.getPausedDigPosition());
    }

    // 12. pause 시 남은 목표 수량 저장 확인
    @Test void pauseSavesRemainingCount() {
        DigController dc = new DigController(null);
        dc.pauseForInventory(new net.minecraft.util.math.BlockPos(0, 64, 0), 7);
        assertEquals(7, dc.getPausedRequestedCount());
    }
}
```

`DigController`에 다음 public 접근자가 없다면 추가하라 (테스트 전용):
- `isPausedForInventory()`
- `pauseForInventory(BlockPos pos, int remainingCount)`
- `resumeFromInventoryPause()`
- `getPausedDigPosition()`
- `getPausedRequestedCount()`

---

## 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

기존 테스트 전부 + 새 테스트 12개 통과.
`coordination/STATE.md` CODEX2 Phase 30 완료 업데이트.

---

## 체크리스트

- [x] DigController.java 전체 + InventoryController.java 전체 읽기
- [x] `InventoryController.isInventoryPressured(int, int)` 추가
- [x] DigController에 pause 상태 필드 3개 추가 (`pausedForInventory`, `pausedDigPosition`, `pausedRequestedCount`)
- [x] `tick()` 에서 인벤토리 압박 감지 → pause → 해소 → resume 흐름 구현
- [x] 200틱 타임아웃 시 완전 abort + `dig:abort:inventory_timeout` 상태 코드
- [x] 기존 abort-immediately 경로를 pause 흐름으로 교체
- [x] `DigControllerInventoryPauseTest` 12개 이상 작성
- [ ] 기존 Dig* 테스트 회귀 없음
- [ ] 전체 빌드 통과

**예상 시간**: 60-90분
