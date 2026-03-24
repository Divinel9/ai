# CODEX2 Phase 15+16 작업 지시서 (50-70분)

**담당 도메인**: 채집/채굴 (GatherController, DigController)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "countGrovesForTest\|PREFERRED_TREE_ORDER\|countGroves" src/main/java/dev/aicompanion/mod/build/DigController.java | head -10
grep -n "matchesPhase13GatherGoldenExamples" src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java | head -5
```

Phase 13+14 완료 확인:
- `countGrovesForTest` + `PREFERRED_TREE_ORDER` 구현
- `DigControllerChopTreeCountTest` 통과
- TNT/Redstone → LAVA, 물 양동이 → WATER 다운그레이드 구현
- `GatherDomainIntegrationTest` 3 시나리오 통과

---

## [A] 채굴 자원 고갈 시 인접 영역 자동 이전

파일: `src/main/java/dev/aicompanion/mod/build/DigController.java`

### 목표
광맥 BFS가 소진되면(frontier 비어있고, 목표 수량 미달) 탐색 반경을 16블록 확장해 새 시작점을 찾는다.

### 구현

```java
private static final int VEIN_EXHAUSTED_EXPAND_RADIUS = 16;

// 광맥 소진 감지:
static boolean isVeinExhausted(int frontierSize, int collected, int target) {
    return frontierSize == 0 && collected < target;
}

static BlockPos findNextSearchOrigin(BlockPos current, int expandRadius, int attemptIndex) {
    // attemptIndex 0=북, 1=동, 2=남, 3=서 방향 expandRadius 블록 이동
    int[] dx = {0, expandRadius, 0, -expandRadius};
    int[] dz = {-expandRadius, 0, expandRadius, 0};
    int idx = attemptIndex % 4;
    return current.add(dx[idx], 0, dz[idx]);
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/build/DigControllerVeinExhaustTest.java` (새로 생성)

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class DigControllerVeinExhaustTest {
    @Test
    void detectsVeinExhaustedWhenFrontierEmptyAndUnderTarget() {
        assertTrue(DigController.isVeinExhausted(0, 3, 10));
        assertFalse(DigController.isVeinExhausted(0, 10, 10));
        assertFalse(DigController.isVeinExhausted(5, 3, 10));
    }

    @Test
    void nextSearchOriginMovesInFourDirections() {
        BlockPos origin = new BlockPos(0, 64, 0);
        BlockPos north = DigController.findNextSearchOrigin(origin, 16, 0);
        BlockPos east  = DigController.findNextSearchOrigin(origin, 16, 1);
        assertEquals(new BlockPos(0, 64, -16), north);
        assertEquals(new BlockPos(16, 64, 0), east);
    }
}
```

---

## [B] 인벤토리 잡템 자동 드롭 (임계치 초과 시)

파일: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`

### 목표
인벤토리가 꽉 찼을 때 우선순위 낮은 아이템을 판별하는 헬퍼 추가.

### 구현

```java
private static final Set<String> LOW_PRIORITY_ITEMS = Set.of(
    "gravel", "sand", "dirt", "cobblestone", "netherrack"
);

static boolean isLowPriorityDrop(String itemId) {
    return LOW_PRIORITY_ITEMS.stream().anyMatch(itemId::contains);
}

static String selectDropCandidate(List<String> inventoryIds) {
    return inventoryIds.stream()
        .filter(GatherController::isLowPriorityDrop)
        .findFirst()
        .orElse(null);
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/GatherControllerInventoryManageTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

final class GatherControllerInventoryManageTest {
    @Test
    void identifiesGravelAsLowPriority() {
        assertTrue(GatherController.isLowPriorityDrop("gravel"));
        assertTrue(GatherController.isLowPriorityDrop("dirt"));
        assertFalse(GatherController.isLowPriorityDrop("diamond"));
    }

    @Test
    void selectsFirstLowPriorityCandidate() {
        List<String> inv = List.of("diamond", "cobblestone", "iron_ingot");
        assertEquals("cobblestone", GatherController.selectDropCandidate(inv));
    }

    @Test
    void returnsNullWhenNoCandidateFound() {
        List<String> inv = List.of("diamond", "iron_ingot", "gold_ingot");
        assertNull(GatherController.selectDropCandidate(inv));
    }
}
```

---

## [C] GatherController 실패 위치 MemorySystem 기록

파일: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`

### 목표
채집 실패(블록 없음/접근 불가) 시 MemorySystem에 실패 위치 기록. 이후 같은 위치 재시도 방지.

### 구현

```java
// failTask() 또는 noTargetFound() 내부:
companion.getMemorySystem().record(
    MemoryEventType.OBSERVATION,
    "채집 실패: " + query + " — 위치 " + companion.getBlockPos().toShortString() + " 에서 대상 없음",
    1,
    companion.getWorld().getTime(),
    companion.getBlockPos()
);
companion.getMemorySystem().recordActionOutcome(
    "gather",
    false,
    companion.getWorld().getTime(),
    companion.getBlockPos(),
    query + ":not_found"
);
```

---

## [D] 드롭 픽업 반경 동적 조정

파일: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`

### 목표
인벤토리가 채워질수록 픽업 반경을 줄여 불필요한 아이템 수집 감소.

### 구현

```java
static double computePickupRadius(int freeSlots, double baseRadius) {
    if (freeSlots <= 0) return 0.0D;
    if (freeSlots >= 10) return baseRadius;
    return baseRadius * (freeSlots / 10.0D);
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/GatherControllerPickupRadiusTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class GatherControllerPickupRadiusTest {
    @Test
    void fullInventoryReturnsZeroRadius() {
        assertEquals(0.0D, GatherController.computePickupRadius(0, 8.0D), 0.001D);
    }

    @Test
    void tenOrMoreFreeSlotsReturnsBaseRadius() {
        assertEquals(8.0D, GatherController.computePickupRadius(10, 8.0D), 0.001D);
        assertEquals(8.0D, GatherController.computePickupRadius(20, 8.0D), 0.001D);
    }

    @Test
    void fiveFreeSlotsReturnsHalfRadius() {
        assertEquals(4.0D, GatherController.computePickupRadius(5, 8.0D), 0.001D);
    }
}
```

---

## [E] 채집 NLU 추가 +8개

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 추가 표현

```java
// pickup_drops 관련
"떨어진 거 줍자", "바닥 아이템 수거해", "드롭 다 모아줘",
// 채굴 지형 관련
"동굴 탐험해줘", "지하 파줘", "광산 더 깊이 파줘",
// 자원 관련
"흑요석 캐줘", "청금석 모아줘"
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java` 에 추가:

```java
@Test
void matchesPhase15GatherGoldenExamples() {
    assertIntent("떨어진 거 줍자", "pickup_drops");
    assertIntent("바닥 아이템 수거해", "pickup_drops");
    assertIntent("동굴 탐험해줘", "gather_resource");
    assertIntent("지하 파줘", "gather_resource");
    assertIntent("흑요석 캐줘", "gather_resource");
    assertIntent("청금석 모아줘", "gather_resource");
    assertIntent("드롭 다 모아줘", "pickup_drops");
    assertIntent("광산 더 깊이 파줘", "gather_resource");
}
```

---

## [F] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

모든 테스트 통과 후:
- `coordination/STATE.md` CODEX2 Phase 15+16 완료 업데이트

---

## 체크리스트

- [x] [A] 광맥 소진 감지 + 인접 영역 이전 + DigControllerVeinExhaustTest
- [x] [B] 저우선순위 아이템 판별 + GatherControllerInventoryManageTest
- [x] [C] GatherController 실패 위치 MemorySystem 기록
- [x] [D] 픽업 반경 동적 조정 computePickupRadius + GatherControllerPickupRadiusTest
- [x] [E] 채집 NLU +8개 + matchesPhase15GatherGoldenExamples
- [ ] [F] `./gradlew test` 전체 통과

## 결과 메모

- `DigController`:
  - `isVeinExhausted()` / `findNextSearchOrigin()` / `findExpandedVeinSearchTarget()`로 광맥 frontier 소진 뒤 북/동/남/서 16블록 확장 origin 재탐색 추가
  - `DigControllerVeinExhaustTest` 추가
- `GatherController`:
  - `LOW_PRIORITY_ITEMS`, `isLowPriorityDrop()`, `selectDropCandidate()` 추가
  - 인벤토리 full abort 시 낮은 우선순위 아이템 힌트를 붙이고, 실패 위치를 `failed_gather` POI + observation/action outcome으로 기록
  - `computePickupRadius()` + `effectivePickupRadius()`로 free slot 기반 드롭 픽업 반경 축소
  - `GatherControllerInventoryManageTest`, `GatherControllerPickupRadiusTest` 추가
- `KoreanIntentHeuristics` / `NluGoldenSetTest`:
  - `떨어진 거 줍자`, `바닥 아이템 수거해`, `드롭 다 모아줘`, `지하 파줘`, `광산 더 깊이 파줘`, `흑요석 캐줘`, `청금석 모아줘`, `동굴 탐험해줘` coverage 추가
- 검증:
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel` 실행, `:test`까지 진입 후 shared dialogue 회귀 4건으로 실패
  - 실패 테스트: `NluGoldenSetTest.matchesPhase15BuildGoldenExamples`, `NluGoldenSetTest.matchesPhase15CombatGoldenExamples`, `KoreanIntentHeuristicsRegressionTest.routesRunAwayRequestToRecoveryAction`, `KoreanIntentHeuristicsRegressionTest.routesFarmHarvestRequestToCanonicalFarmAction`

**예상 시간**: 55-65분
