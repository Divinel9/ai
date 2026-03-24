# CODEX1 Phase 19 작업 지시서 (25-35분)

**담당 도메인**: 전투 (CombatController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "matchesStopCombat\|matchesCombatStyle\|matchesProtectPlayer" src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java | head -5
```

Phase 17+18 완료 확인:
- `KoreanIntentHeuristics` 인라인 `has()` 키워드 → `RegistryLexicon.matchesXxx()` 이전 완료
- `CombatController` 자연어 알림 제거 완료

---

## [A] 다중 타겟 위협도 점수화

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
3마리 이상 적이 있을 때 크리퍼 > 원거리 > 근접 순서로 자동 우선순위를 매기는 점수 함수 추가.

### 구현

```java
private static final int THREAT_CREEPER    = 100;
private static final int THREAT_RANGED     = 60;
private static final int THREAT_MELEE      = 30;

static int computeThreatScore(String typeKey, double distanceSq) {
    boolean isCreeper = typeKey.contains("creeper");
    boolean isRanged  = RegistryLexicon.isRangedHostile(typeKey.replace("minecraft:", ""));
    int base = isCreeper ? THREAT_CREEPER : isRanged ? THREAT_RANGED : THREAT_MELEE;
    // 가까울수록 점수 높이기: distanceSq < 25(5블록^2) → +20
    int proximityBonus = distanceSq < 25.0D ? 20 : 0;
    return base + proximityBonus;
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/combat/CombatControllerThreatScoreTest.java` (새로 생성)

```java
package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CombatControllerThreatScoreTest {
    @Test
    void creeperScoresHighest() {
        int creeper = CombatController.computeThreatScore("minecraft:creeper", 30.0D);
        int zombie  = CombatController.computeThreatScore("minecraft:zombie",  30.0D);
        assertTrue(creeper > zombie);
    }

    @Test
    void rangedScoresAboveMelee() {
        int skeleton = CombatController.computeThreatScore("minecraft:skeleton", 30.0D);
        int zombie   = CombatController.computeThreatScore("minecraft:zombie",   30.0D);
        assertTrue(skeleton > zombie);
    }

    @Test
    void proximityBonusAppliedWhenClose() {
        int far   = CombatController.computeThreatScore("minecraft:zombie", 30.0D);
        int close = CombatController.computeThreatScore("minecraft:zombie",  4.0D);
        assertEquals(20, close - far);
    }
}
```

---

## [B] NLU 황금 테스트셋: 전투 +5개

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase19CombatGoldenExamples() {
    assertIntent("크리퍼 먼저 잡아", "attack_target");
    assertIntent("원거리 적 먼저 처리해", "attack_target");
    assertIntent("적 너무 많아 잠깐 물러서", "stop_combat");
    assertIntent("나 체력 낮으니까 도망쳐", "stop_combat");
    assertIntent("가장 가까운 적 먼저 때려", "attack_target");
}
```

---

## [C] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX1 Phase 19 완료 업데이트.

---

## 체크리스트

- [ ] [A] computeThreatScore + CombatControllerThreatScoreTest
- [ ] [B] matchesPhase19CombatGoldenExamples (NluGoldenSetTest)
- [ ] [C] `./gradlew test` 전체 통과

**예상 시간**: 25-30분
