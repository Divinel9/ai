# CODEX1 Phase 15+16 작업 지시서 (50-70분)

**담당 도메인**: 전투 (CombatController, AsyncDialogueOrchestrator)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "shouldAutoRetreat\|AUTO_RETREAT_HEALTH_RATIO\|lastRetreatNotifyTick" src/main/java/dev/aicompanion/mod/combat/CombatController.java | head -10
grep -n "matchesPhase13CombatGoldenExamples\|matchesPhase13Combat" src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java | head -5
```

Phase 13+14 완료 확인:
- `shouldAutoRetreatForTest` 구현 (체력 30% 자동 후퇴)
- `CombatControllerAutoRetreatTest` 통과
- `KoreanIntentHeuristicsPhase13CombatTest` 통과
- NluGoldenSetTest `matchesPhase13CombatGoldenExamples` 통과

---

## [A] 크리퍼 근접 거리 정밀 제어

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
크리퍼가 4블록 이내로 접근하면 즉시 반대 방향으로 후퇴 이동 명령을 내린다.

### 구현

```java
private static final double CREEPER_SAFE_DISTANCE_SQ = 16.0D; // 4블록^2
private static final int CREEPER_EVADE_COOLDOWN = 10; // 0.5초
private int lastCreeperEvadeTick = 0;

// tick() 내 타겟 처리 루프에서:
static boolean isCreeperTooClose(LivingEntity target, double distanceSq) {
    String typeKey = EntityType.getId(target.getType()).toString();
    return typeKey.contains("creeper") && distanceSq < CREEPER_SAFE_DISTANCE_SQ;
}
```

### 테스트 헬퍼 추가
```java
static boolean isCreeperTooCloseForTest(String typeKey, double distanceSq) {
    return typeKey.contains("creeper") && distanceSq < CREEPER_SAFE_DISTANCE_SQ;
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/combat/CombatControllerCreeperEvadeTest.java` (새로 생성)

```java
package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CombatControllerCreeperEvadeTest {
    @Test
    void creeperTooCloseWhenWithinFourBlocks() {
        assertTrue(CombatController.isCreeperTooCloseForTest("minecraft:creeper", 15.9D));
        assertFalse(CombatController.isCreeperTooCloseForTest("minecraft:creeper", 16.0D));
    }

    @Test
    void nonCreeperDoesNotTriggerEvade() {
        assertFalse(CombatController.isCreeperTooCloseForTest("minecraft:zombie", 5.0D));
    }
}
```

---

## [B] 키팅 방향 전환 개선: 벽/절벽 감지

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
키팅 중 전방이 벽이거나 절벽이면 방향을 90도 회전.

### 구현

```java
// kitingDirection 결정 시:
static int adjustKitingDirectionForObstacle(int currentDir, boolean frontBlocked) {
    if (frontBlocked) {
        return (currentDir + 1) % 4; // 90도 회전
    }
    return currentDir;
}
```

### 테스트 추가
파일: `src/test/java/dev/aicompanion/mod/combat/CombatControllerKitingTest.java` 에 메서드 추가:

```java
@Test
void adjustsKitingDirectionWhenFrontBlocked() {
    assertEquals(1, CombatController.adjustKitingDirectionForObstacle(0, true));
    assertEquals(2, CombatController.adjustKitingDirectionForObstacle(1, true));
    assertEquals(0, CombatController.adjustKitingDirectionForObstacle(0, false));
}
```

---

## [C] 전투 기억 학습: 적 유형별 약점 요약

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
MemorySystem COMBAT 이력에서 자주 등장하는 적 유형을 집계하여 다음 전투 시 우선 타겟 힌트로 활용.

### 구현

```java
static String summarizeDefeatedTypes(Map<String, Integer> typeCountMap) {
    if (typeCountMap == null || typeCountMap.isEmpty()) return "없음";
    return typeCountMap.entrySet().stream()
        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
        .limit(3)
        .map(e -> e.getKey() + " " + e.getValue() + "마리")
        .collect(java.util.stream.Collectors.joining(", "));
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/combat/CombatMemorySummaryTest.java` (새로 생성)

```java
package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class CombatMemorySummaryTest {
    @Test
    void summarizesTopThreeDefeatedTypes() {
        Map<String, Integer> types = Map.of("zombie", 5, "skeleton", 3, "creeper", 7, "spider", 1);
        String summary = CombatController.summarizeDefeatedTypes(types);
        assertTrue(summary.contains("creeper"), summary);
        assertTrue(summary.contains("zombie"), summary);
    }

    @Test
    void returnsNoneForEmptyMap() {
        assertEquals("없음", CombatController.summarizeDefeatedTypes(Map.of()));
    }
}
```

---

## [D] AsyncDialogueOrchestrator 전투 발화 다양성 5종

파일: `src/main/java/dev/aicompanion/mod/dialogue/AsyncDialogueOrchestrator.java`

### 목표
전투 완료 시 매번 같은 메시지 대신 5종 랜덤 발화.

### 구현

```java
private static final String[] COMBAT_COMPLETE_MESSAGES = {
    "처리 완료했어요!",
    "다 해결했습니다!",
    "적을 물리쳤어요.",
    "전투 끝! 안전해졌어요.",
    "깔끔하게 정리했어요."
};

static String pickCombatCompleteMessage(int seed) {
    return COMBAT_COMPLETE_MESSAGES[Math.abs(seed) % COMBAT_COMPLETE_MESSAGES.length];
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/dialogue/AsyncDialogueOrchestratorVarietyTest.java` (새로 생성)

```java
package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class AsyncDialogueOrchestratorVarietyTest {
    @Test
    void combatCompleteMessagesHaveFiveVariants() {
        Set<String> messages = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            messages.add(AsyncDialogueOrchestrator.pickCombatCompleteMessage(i));
        }
        assertEquals(5, messages.size());
    }

    @Test
    void messageSelectionIsIndexBased() {
        String m0 = AsyncDialogueOrchestrator.pickCombatCompleteMessage(0);
        String m5 = AsyncDialogueOrchestrator.pickCombatCompleteMessage(5);
        assertEquals(m0, m5); // 5 % 5 == 0
    }
}
```

---

## [E] NLU 황금 테스트셋: 전투 +10개 (누적 100개 목표)

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase15CombatGoldenExamples() {
    assertIntent("크리퍼 너무 가까워 도망쳐", "stop_combat");
    assertIntent("좀비 5마리 한꺼번에 잡아", "attack_target");
    assertIntent("활 들고 멀리서 쏴", "combat_style");
    assertIntent("스켈레톤 뒤로 돌아가서 때려", "attack_target");
    assertIntent("내 체력 낮으면 먼저 도망가", "stop_combat");
    assertIntent("엔더맨 눈 마주치지 마", "attack_target");
    assertIntent("방패로 막으면서 공격해", "combat_style");
    assertIntent("전투 다 끝났어 쉬어", "stop_combat");
    assertIntent("나 대신 막아줘", "protect_player");
    assertIntent("거미 독 조심해서 싸워", "attack_target");
}
```

---

## [F] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

모든 테스트 통과 후:
- `coordination/STATE.md` CODEX1 Phase 15+16 완료 업데이트

---

## 체크리스트

- [x] [A] 크리퍼 4블록 이내 즉시 회피 + CombatControllerCreeperEvadeTest
- [x] [B] 키팅 방향 90도 회전 (장애물 감지) + KitingTest 추가
- [x] [C] 전투 기억 약점 집계 summarizeDefeatedTypes + CombatMemorySummaryTest
- [x] [D] 전투 완료 발화 5종 pickCombatCompleteMessage + AsyncDialogueOrchestratorVarietyTest
- [x] [E] NluGoldenSetTest 전투 +10개 (matchesPhase15CombatGoldenExamples)
- [x] [F] `./gradlew test` 전체 통과

**예상 시간**: 50-60분
