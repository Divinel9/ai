# CODEX2 Phase 13+14 작업 지시서 (50-70분)

**담당 도메인**: 채집/채굴 (GatherController, DigController, InventoryController)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

> 세션 결과 체크리스트
> - [x] [A] UUID 기반 드롭 픽업 중복 방지 구현/확인
> - [x] [B] GatherController 채집 완료 MemorySystem 기록
> - [x] [C] 나무 종류 선호도 + 그로브 카운트 + DigControllerChopTreeCountTest
> - [x] [D] 전진 위험 감지 고도화 (TNT, 물 양동이 처리)
> - [x] [E] 채집 NLU +8개 + NluGoldenSetTest 추가
> - [x] [F] GatherDomainIntegrationTest 3 시나리오
> - [ ] [G] Gradle 대상 테스트/전체 build 통과
>   메모: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel`, `./gradlew test --tests "dev.aicompanion.mod.gather.GatherDomainIntegrationTest" --no-parallel`, `./gradlew test --tests "dev.aicompanion.mod.dialogue.NluGoldenSetTest" --no-parallel`, `./gradlew build --no-parallel` 모두 sandbox daemon socket 제한(`java.net.SocketException: Operation not permitted`)으로 bootstrap 단계에서 차단됨.

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "expandVeinFrontier\|ForwardHazard\|pickedUpEntityIds\|isAlmostFull" src/main/java/dev/aicompanion/mod/build/DigController.java src/main/java/dev/aicompanion/mod/gather/GatherController.java | head -20
```

Phase 11+12 완료 확인:
- `expandVeinFrontier` 구현 (DigController 1720라인 근처)
- `ForwardHazard` enum + `previewForwardHazard`, `shouldAbortForForwardHazard`
- `isAlmostFull()` 임계값 = 3 미만 free slots
- `DigControllerVeinTest`, `DigControllerToolSelectionTest` 통과

---

## [A] 드롭 픽업 중복 방지: UUID 기반

파일: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`

### 목표
같은 아이템 엔티티를 여러 틱에 걸쳐 중복 픽업 시도하는 것을 방지.

### 확인
```bash
grep -n "pickedUpEntityIds\|shouldAttemptPickupEntity" src/main/java/dev/aicompanion/mod/gather/GatherController.java | head -10
```

Phase 11에서 이미 구현됐을 수 있음. 없으면:

```java
// 필드 추가
private final Set<UUID> pickedUpEntityIds = new LinkedHashSet<>();
private static final int PICKUP_UUID_CACHE_MAX = 64;

// shouldAttemptPickupEntity 메서드
private boolean shouldAttemptPickupEntity(UUID entityId) {
    return !this.pickedUpEntityIds.contains(entityId);
}

private void markPickedUp(UUID entityId) {
    this.pickedUpEntityIds.add(entityId);
    while (this.pickedUpEntityIds.size() > PICKUP_UUID_CACHE_MAX) {
        this.pickedUpEntityIds.remove(this.pickedUpEntityIds.iterator().next());
    }
}
```

테스트 헬퍼 확인:
```java
static boolean shouldAttemptPickupEntityForTest(Set<UUID> picked, UUID id, boolean inRange) {
    return inRange && !picked.contains(id);
}
```

### 테스트 확인
`GatherControllerProgressTest.avoidsDuplicatePickupAttemptsForSameItemEntityUuid` 가 이미 있을 수 있음. 없으면 추가.

---

## [B] 채집 완료 시 MemorySystem 기록

파일: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`

### 목표
채집 완료 또는 실패 시 MemorySystem에 기록.

```java
// completeTask() 내부에 추가:
companion.getMemorySystem().record(
    MemoryEventType.OBSERVATION,
    "채집 완료: " + query + " " + collected + "개 수집",
    2,
    companion.getWorld().getTime(),
    companion.getBlockPos()
);
companion.getMemorySystem().recordActionOutcome(
    "gather",
    true,
    companion.getWorld().getTime(),
    companion.getBlockPos(),
    query + ":" + collected
);
```

---

## [C] 나무 종류별 선호도 + chop_tree 그로브 카운트 정밀화

파일: `src/main/java/dev/aicompanion/mod/build/DigController.java`

### C-1. 나무 종류별 우선순위

채굴 타겟이 "wood"이거나 "나무"일 때, 선호 나무 종류 순서 지정:

```java
private static final List<String> PREFERRED_TREE_ORDER = List.of(
    "oak", "spruce", "birch", "jungle", "acacia", "dark_oak"
);
```

`resolvedTreeType(String task)` 에서 선호도 순서 적용 확인.

### C-2. chop_tree 그로브 카운트 정밀화

현재 `previewChoppedTreeLogCluster` 는 연결된 통나무 집합을 반환한다. 클러스터 ≥ 3블록이면 독립적인 "1그루"로 계산:

```java
static int countGroves(Set<Long> connectedLogs) {
    // 3개 이상 연결된 통나무 집합을 1그루로 카운트
    return connectedLogs.size() >= 3 ? 1 : 0;
}
```

### C-3. 테스트
파일: `src/test/java/dev/aicompanion/mod/build/DigControllerChopTreeCountTest.java`

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class DigControllerChopTreeCountTest {
    @Test
    void countsGroveAsOneWhenThreeOrMoreLogsConnected() {
        Set<Long> logs = Set.of(
            new BlockPos(0, 64, 0).asLong(),
            new BlockPos(0, 65, 0).asLong(),
            new BlockPos(0, 66, 0).asLong()
        );
        assertEquals(1, DigController.countGrovesForTest(logs));
    }

    @Test
    void countsTwoSeparateSingleLogsAsZeroGroves() {
        Set<Long> logs = Set.of(
            new BlockPos(0, 64, 0).asLong(),
            new BlockPos(0, 65, 0).asLong()
        );
        assertEquals(0, DigController.countGrovesForTest(logs));
    }
}
```

테스트 헬퍼:
```java
static int countGrovesForTest(Set<Long> connectedLogs) {
    return countGroves(connectedLogs);
}
```

---

## [D] 채굴 위험 감지 고도화

파일: `src/main/java/dev/aicompanion/mod/build/DigController.java`

Phase 11에서 `ForwardHazard.LAVA/VOID/WATER`를 3블록 전방까지 탐지한다.

### 추가 구현
레드스톤 블록 감지 (폭탄 회피):
```java
// previewForwardHazard() 내부 루프에 추가:
if (state.isOf(Blocks.TNT) || state.isOf(Blocks.REDSTONE_BLOCK)) {
    return ForwardHazard.LAVA; // 위험으로 분류
}
```

채굴 중 물 감지 후 물 양동이 소지 여부 체크:
```java
if (forwardHazard == ForwardHazard.WATER
    && this.inventoryController.countMatchingTarget("bucket") > 0) {
    // 물 양동이가 있으면 WATER 위험을 SAFE로 다운그레이드
    return ForwardHazard.SAFE;
}
```

---

## [E] 채집 NLU 표현 +8개

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 추가 표현

현재 `gatherIntent`, `miningIntent` 조건에 추가:

```java
// 광물 채굴 관련
"철광석 캐와", "금광석 찾아", "다이아 캐줘", "에메랄드 캐",
// 나무 관련
"나무 좀 가져와", "목재 구해줘", "원목 모아줘",
// 드롭 아이템
"바닥 아이템 다 줍자"
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java` 에 추가:

```java
@Test
void matchesPhase13GatherGoldenExamples() {
    assertIntent("철광석 캐와", "gather_resource");
    assertIntent("다이아 캐줘", "gather_resource");
    assertIntent("나무 좀 가져와", "chop_tree");
    assertIntent("목재 구해줘", "chop_tree");
    assertIntent("에메랄드 캐", "gather_resource");
    assertIntent("바닥 아이템 다 줍자", "pickup_drops");
    assertIntent("원목 모아줘", "chop_tree");
    assertIntent("금광석 찾아", "gather_resource");
}
```

---

## [F] GatherDomainIntegrationTest 시나리오 추가

파일: `src/test/java/dev/aicompanion/mod/gather/GatherDomainIntegrationTest.java` 확인 후 없으면 생성:

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class GatherDomainIntegrationTest {
    @Test
    void abortsTriggerWhenInventoryNearlyFull() {
        // isAlmostFull threshold = 3 (Phase 11 구현)
        assertTrue(GatherController.shouldAbortGatherForInventoryFullForTest(0));
        assertTrue(GatherController.shouldAbortGatherForInventoryFullForTest(2));
        assertFalse(GatherController.shouldAbortGatherForInventoryFullForTest(3));
    }

    @Test
    void pickupFilterMatchesDiamondExactly() {
        assertTrue(GatherController.matchesPickupDropFilterForTest("diamond", "item.minecraft.diamond", "diamond"));
        assertFalse(GatherController.matchesPickupDropFilterForTest("diamond_block", "block.minecraft.diamond_block", "diamond"));
    }

    @Test
    void ironOreFamilyGroupMatchesRawIron() {
        assertTrue(GatherController.matchesPickupDropFilterForTest("raw_iron", "item.minecraft.raw_iron", "iron_ore"));
        assertFalse(GatherController.matchesPickupDropFilterForTest("gold_ore", "block.minecraft.gold_ore", "iron_ore"));
    }
}
```

---

## [G] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

모든 테스트 통과 후:
- `coordination/STATE.md` CODEX2 Phase 13+14 완료 업데이트
- `coordination/VISIBLE_BACKLOG.md` 완료 항목 체크

---

## 체크리스트

- [x] [A] UUID 기반 드롭 픽업 중복 방지 구현/확인
- [x] [B] GatherController 채집 완료 MemorySystem 기록
- [x] [C] 나무 종류 선호도 + 그로브 카운트 + DigControllerChopTreeCountTest
- [x] [D] 전진 위험 감지 고도화 (TNT, 물 양동이 처리)
- [x] [E] 채집 NLU +8개 + NluGoldenSetTest 추가
- [x] [F] GatherDomainIntegrationTest 3 시나리오
- [ ] [G] `./gradlew test` 전체 통과

**예상 시간**: 55-65분
