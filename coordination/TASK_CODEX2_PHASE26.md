# CODEX2 Phase 26 작업 지시서 (50-70분)

**담당 도메인**: 채굴 (DigController) + 수집 (GatherController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙 (반드시 준수)

- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- **RegistryLexicon**에 한국어 구문 목록 추가 금지.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "inferForwardHazard\|shouldAbortAdvance\|shouldSkipDrop\|addPickedUp" \
  src/main/java/dev/aicompanion/mod/build/DigController.java \
  src/main/java/dev/aicompanion/mod/gather/GatherController.java | head -15
```

Phase 22 완료 확인: `inferForwardHazard`, `shouldAbortAdvance` static 메서드 존재.
Phase 19 완료 확인: `shouldSkipDrop`, `addPickedUp` 메서드 존재.

---

## 작업 개요

Phase 22에서 만든 `inferForwardHazard` / `shouldAbortAdvance`가 **실제 채굴 전진 분기에 연결되지 않았다**.
Phase 19에서 만든 `shouldSkipDrop` / `addPickedUp`도 실제 픽업 루프와의 연결이 약할 수 있다.
이번 Phase는 두 helper를 실제 runtime 흐름에 end-to-end로 연결한다.

---

## [A] 파일 먼저 읽기

다음 파일을 전부 읽고 로직을 파악한 뒤 수정에 들어갈 것:

1. `src/main/java/dev/aicompanion/mod/build/DigController.java` — 전체
   - `classifyForwardHazardBlockIds()` 또는 전방 블록 검사 메서드를 찾아라
   - 채굴 전진 로직(`advanceToTarget`, `tick()` 내부 이동 분기)을 찾아라
2. `src/main/java/dev/aicompanion/mod/gather/GatherController.java` — 전체
   - 드롭 아이템 픽업 루프를 찾아라 (`tickPickupDrops` 또는 유사 메서드)
   - `pickedUpEntityIds` Set이 선언된 위치와 초기화 방식을 확인하라

---

## [B] DigController: inferForwardHazard 런타임 연결

### B-1. classifyForwardHazardBlockIds 개선

기존에 전방 블록을 검사하는 메서드(`classifyForwardHazardBlockIds` 또는 유사 메서드)를 찾아서,
`inferForwardHazard`를 내부에서 호출하도록 수정한다.

기존 로직이 블록 ID 문자열 비교로 위험을 분류하고 있다면, 해당 비교 로직을 제거하고 `inferForwardHazard`로 위임:

```java
// 기존: blockId.contains("lava") || blockId.contains("magma") ... (중복 비교)
// 수정: inferForwardHazard로 위임
private String classifyHazardForBlock(String blockId) {
    // inferForwardHazard가 이미 lava/nether/none을 분류함
    return inferForwardHazard(blockId);
}
```

### B-2. 채굴 전진 분기에서 shouldAbortAdvance 적용

채굴 전진(이동) 로직에서 다음 블록의 hazard를 검사한 뒤 `shouldAbortAdvance` 결과에 따라 즉시 중단:

```java
// 전진 전 hazard 검사
String forwardBlockId = getForwardBlockId(companion); // 기존 로직 활용
String hazard = inferForwardHazard(forwardBlockId);
if (shouldAbortAdvance(hazard)) {
    // 전진 중단, 상태 코드 알림
    notifyOwner(companion, "dig:hazard_abort:" + hazard);
    abortCurrentTask(companion);
    return;
}
```

`getForwardBlockId`가 없다면 전방 1블록의 BlockState를 조회하는 헬퍼를 추가:

```java
/**
 * 현재 이동 방향 기준 전방 1블록의 블록 ID를 반환.
 * 블록이 없거나 공기이면 "air" 반환.
 */
static String peekForwardBlockId(net.minecraft.entity.Entity entity) {
    net.minecraft.util.math.BlockPos forward = entity.getBlockPos().offset(entity.getHorizontalFacing());
    net.minecraft.block.BlockState state = entity.getWorld().getBlockState(forward);
    if (state.isAir()) return "air";
    return net.minecraft.Registry.BLOCK.getId(state.getBlock()).toString();
}
```

---

## [C] GatherController: 픽업 중복 방지 end-to-end 강화

### C-1. pickedUpEntityIds 초기화 방식 확인 및 강화

`pickedUpEntityIds` Set이 `LinkedHashSet`으로 최대 64개로 제한되어 있는지 확인.
없다면 아래 헬퍼를 강화:

```java
/**
 * 픽업 UUID 캐시에 추가. 64개 초과 시 가장 오래된 것 제거.
 * shouldSkipDrop + addPickedUp 계약을 런타임 픽업 루프에서 실제로 사용해야 한다.
 */
static java.util.Set<java.util.UUID> addPickedUpBounded(
        java.util.Set<java.util.UUID> cache, java.util.UUID id, int maxSize) {
    if (cache.contains(id)) return cache;
    if (cache.size() >= maxSize) {
        java.util.UUID oldest = cache.iterator().next();
        cache.remove(oldest);
    }
    cache.add(id);
    return cache;
}
```

### C-2. 픽업 루프에서 shouldSkipDrop 실제 호출 확인

드롭 아이템을 순회하는 픽업 루프를 찾아, `shouldSkipDrop(entityId, pickedUpEntityIds)` 호출이
**반드시** 루프 첫 줄에 있는지 확인하고, 없다면 추가:

```java
// 드롭 픽업 루프 (기존 코드에 shouldSkipDrop 연결 확인/추가)
for (ItemEntity item : nearbyDrops) {
    UUID id = item.getUuid();
    if (shouldSkipDrop(id, pickedUpEntityIds)) continue; // ← 이 호출이 없으면 추가
    // 실제 픽업 로직...
    addPickedUp(pickedUpEntityIds, id);
}
```

---

## [D] 테스트

### D-1. 기존 DigControllerHazardInferTest (Phase 22) 전부 통과 확인

```bash
grep -n "DigControllerHazardInferTest" src/test/java/dev/aicompanion/mod/build/DigControllerHazardInferTest.java
```

### D-2. 새 통합 테스트 파일 생성

파일: `src/test/java/dev/aicompanion/mod/build/DigControllerHazardIntegrationTest.java`

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class DigControllerHazardIntegrationTest {

    @Test
    void inferHazardCalledFromClassify_lavaBlockAborts() {
        // classifyHazardForBlock이 inferForwardHazard를 내부에서 호출하면
        // lava 블록은 반드시 "lava" 분류 → shouldAbortAdvance true
        String hazard = DigController.inferForwardHazard("minecraft:lava");
        assertTrue(DigController.shouldAbortAdvance(hazard),
            "lava 블록은 전진 중단이어야 함");
    }

    @Test
    void redstoneLampInfersLavaAndAborts() {
        String hazard = DigController.inferForwardHazard("minecraft:redstone_lamp");
        assertEquals("lava", hazard);
        assertTrue(DigController.shouldAbortAdvance(hazard));
    }

    @Test
    void netherBlockDoesNotAbort() {
        String hazard = DigController.inferForwardHazard("minecraft:netherrack");
        assertEquals("nether", hazard);
        assertFalse(DigController.shouldAbortAdvance(hazard),
            "nether 블록은 경고만, 전진 중단 아님");
    }

    @Test
    void safeBlockAllowsAdvance() {
        String hazard = DigController.inferForwardHazard("minecraft:stone");
        assertEquals("none", hazard);
        assertFalse(DigController.shouldAbortAdvance(hazard));
    }
}
```

파일: `src/test/java/dev/aicompanion/mod/gather/GatherControllerPickupDedupeIntegrationTest.java`

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class GatherControllerPickupDedupeIntegrationTest {

    @Test
    void shouldSkipDropReturnsTrueForAlreadyPickedUp() {
        Set<UUID> cache = new LinkedHashSet<>();
        UUID id = UUID.randomUUID();
        GatherController.addPickedUp(cache, id);
        assertTrue(GatherController.shouldSkipDrop(id, cache));
    }

    @Test
    void shouldSkipDropReturnsFalseForNewItem() {
        Set<UUID> cache = new LinkedHashSet<>();
        UUID id = UUID.randomUUID();
        assertFalse(GatherController.shouldSkipDrop(id, cache));
    }

    @Test
    void addPickedUpBounded_evictsOldestWhenFull() {
        Set<UUID> cache = new LinkedHashSet<>();
        UUID first = UUID.randomUUID();
        GatherController.addPickedUp(cache, first);
        // 64개를 채운 뒤 65번째를 추가하면 첫 번째가 제거되어야 함
        for (int i = 1; i < 64; i++) {
            GatherController.addPickedUp(cache, UUID.randomUUID());
        }
        assertEquals(64, cache.size());
        GatherController.addPickedUp(cache, UUID.randomUUID());
        // 64개 유지, 첫 번째 제거
        assertEquals(64, cache.size());
        assertFalse(cache.contains(first), "캐시가 꽉 찼을 때 첫 번째 항목이 제거되어야 함");
    }
}
```

---

## [E] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX2 Phase 26 완료 업데이트.

---

## 체크리스트

- [x] [A] DigController.java 전체 + GatherController.java 전체 파악 (hazard 분기, 픽업 루프 위치 확인)
- [x] [B-1] `classifyForwardHazardBlockIds` 또는 유사 메서드가 `inferForwardHazard`를 호출하도록 수정
- [x] [B-2] 채굴 전진 분기에서 `shouldAbortAdvance` 결과로 즉시 중단 + 상태 코드 알림 연결
- [x] [C-1] `pickedUpEntityIds` 64개 바운드 제한 확인/강화
- [x] [C-2] 드롭 픽업 루프 첫 줄에 `shouldSkipDrop` 호출 확인/추가
- [ ] [D] 통합 테스트 7개 전부 통과 (DigControllerHazardIntegrationTest 4 + GatherControllerPickupDedupeIntegrationTest 3)
- [ ] [E] 전체 빌드 통과

**예상 시간**: 50-70분

## 실행 메모

- 구현 완료:
  - `DigController` 전진 이동 분기에 target-directed hazard probe 연결
  - `GatherController` pickup 후보 루프에서 UUID skip first-check 연결
  - 통합 테스트 2개 파일 추가
- 검증 blocker:
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon` 실행이 sandbox socket 정책에 막혀 `java.net.SocketException: Operation not permitted` 발생
