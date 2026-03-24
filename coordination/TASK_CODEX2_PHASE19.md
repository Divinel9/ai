# CODEX2 Phase 19 작업 지시서 (25-35분)

**담당 도메인**: 채집/채굴 (GatherController, DigController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "isLowPriorityGatherItem\|matchesChopTree\|matchesPickupDrops" src/main/java/dev/aicompanion/mod/dialogue/RegistryLexicon.java | head -5
```

Phase 17+18 완료 확인:
- `RegistryLexicon.isLowPriorityGatherItem()` 추가 완료
- `GatherController` 자연어 알림 제거 완료

---

## [A] 드롭 픽업 UUID 중복 방지 완성

파일: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`

### 목표
이미 픽업한 드롭 엔티티를 UUID로 추적해서 같은 아이템을 두 번 시도하지 않도록 완성.

### 구현

```java
// pickedUpEntityIds가 이미 있다면 아래 헬퍼 추가 (없으면 필드 포함해서 추가)
static boolean shouldSkipDrop(java.util.UUID entityId, java.util.Set<java.util.UUID> pickedUp) {
    return pickedUp != null && pickedUp.contains(entityId);
}

static java.util.Set<java.util.UUID> addPickedUp(java.util.Set<java.util.UUID> pickedUp, java.util.UUID entityId) {
    if (pickedUp == null) pickedUp = new java.util.LinkedHashSet<>();
    pickedUp.add(entityId);
    // 최대 64개 유지
    if (pickedUp.size() > 64) {
        pickedUp.remove(pickedUp.iterator().next());
    }
    return pickedUp;
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/GatherControllerDropDedupeTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class GatherControllerDropDedupeTest {
    @Test
    void skipsAlreadyPickedUpEntity() {
        UUID id = UUID.randomUUID();
        Set<UUID> picked = new LinkedHashSet<>();
        picked.add(id);
        assertTrue(GatherController.shouldSkipDrop(id, picked));
    }

    @Test
    void doesNotSkipNewEntity() {
        UUID id = UUID.randomUUID();
        Set<UUID> picked = new LinkedHashSet<>();
        assertFalse(GatherController.shouldSkipDrop(id, picked));
    }

    @Test
    void boundedCacheEvictsOldestAt65() {
        Set<UUID> picked = new LinkedHashSet<>();
        for (int i = 0; i < 64; i++) {
            picked = GatherController.addPickedUp(picked, UUID.randomUUID());
        }
        assertEquals(64, picked.size());
        UUID extra = UUID.randomUUID();
        picked = GatherController.addPickedUp(picked, extra);
        assertEquals(64, picked.size());
        assertTrue(picked.contains(extra));
    }
}
```

---

## [B] NLU 황금 테스트셋: 채집 +5개

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase19GatherGoldenExamples() {
    assertIntent("주변 드롭 다 주워", "pickup_drops");
    assertIntent("철 광석 10개 캐줘", "gather_resource");
    assertIntent("동굴 안에서 자원 모아", "gather_resource");
    assertIntent("나무 5그루 잘라줘", "chop_tree");
    assertIntent("땅에 떨어진 아이템 챙겨", "pickup_drops");
}
```

---

## [C] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX2 Phase 19 완료 업데이트.

---

## 체크리스트

- [x] [A] shouldSkipDrop / addPickedUp + GatherControllerDropDedupeTest
- [x] [B] matchesPhase19GatherGoldenExamples (NluGoldenSetTest)
- [ ] [C] `./gradlew test` 전체 통과

**예상 시간**: 25-30분

## 실행 결과

- `GatherController`에 `shouldSkipDrop(UUID, Set<UUID>)` / `addPickedUp(Set<UUID>, UUID)`를 추가하고 기존 dedupe 경로(`shouldAttemptPickupEntity`, `rememberPickedUpEntity`)도 같은 helper를 쓰도록 정리했다.
- `GatherControllerDropDedupeTest`를 추가해 중복 UUID skip, 신규 UUID 허용, 64개 bounded cache eviction을 검증하도록 했다.
- `NluGoldenSetTest.matchesPhase19GatherGoldenExamples()`를 추가했고, hidden golden asset이 없어도 돌아가도록 supplemental sample에 `주변 드롭 다 주워`, `철 광석 10개 캐줘`, `동굴 안에서 자원 모아`, `나무 5그루 잘라줘`, `땅에 떨어진 아이템 챙겨`를 보강했다.
- `RegistryLexicon`은 heuristic 인라인 하드코딩 없이 Phase 19 드롭/광물 표현을 받도록 matcher phrase만 최소 확장했다.
- 검증:
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.gather.GatherControllerDropDedupeTest" --tests "dev.aicompanion.mod.dialogue.NluGoldenSetTest" --no-parallel --no-daemon`
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
  - 결과: 두 명령 모두 sandbox가 single-use Gradle daemon bootstrap socket을 막아 시작 단계에서 실패 (`java.net.SocketException: Operation not permitted`)
