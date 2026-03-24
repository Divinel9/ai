# CODEX1 Phase 21 작업 지시서 (25-35분)

**담당 도메인**: 전투 (CombatController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙 (반드시 준수)

- **RegistryLexicon**에 한국어 구문 목록 추가 금지. 동의어→ID 매핑(`resolveEntity` 등)만 허용.
- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용 (`combat:retreat:low_health` 등).
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "isCombatStateClean\|computeThreatScore" src/main/java/dev/aicompanion/mod/combat/CombatController.java | head -5
```

Phase 19+20 완료 확인: `computeThreatScore`, `isCombatStateClean` 구현 완료.

---

## [A] 전투 기억 학습: 최빈 적 유형 집계

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
`MemorySystem`의 COMBAT 이벤트 태그에서 적 유형 등장 빈도를 집계해 가장 자주 마주친 적 유형을 반환.
다음 전투에서 해당 적 유형을 우선 타겟 힌트로 활용할 수 있도록 준비.

### 구현

```java
/**
 * COMBAT 이벤트 태그 목록(예: ["zombie","creeper","zombie","skeleton"])에서
 * 가장 많이 등장한 적 유형을 반환. 동수 시 먼저 등장한 쪽 우선.
 * 빈 목록이면 빈 문자열 반환.
 */
static String computeMostFrequentEnemy(java.util.List<String> enemyTypeLog) {
    if (enemyTypeLog == null || enemyTypeLog.isEmpty()) return "";
    java.util.Map<String, Integer> freq = new java.util.LinkedHashMap<>();
    for (String type : enemyTypeLog) {
        freq.merge(type, 1, Integer::sum);
    }
    return freq.entrySet().stream()
        .max(java.util.Map.Entry.comparingByValue())
        .map(java.util.Map.Entry::getKey)
        .orElse("");
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/combat/CombatMemoryLearningTest.java` (새로 생성)

```java
package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

final class CombatMemoryLearningTest {
    @Test
    void returnsEmptyForEmptyLog() {
        assertEquals("", CombatController.computeMostFrequentEnemy(List.of()));
        assertEquals("", CombatController.computeMostFrequentEnemy(null));
    }

    @Test
    void returnsMostFrequentEnemy() {
        List<String> log = List.of("zombie", "creeper", "zombie", "zombie", "skeleton");
        assertEquals("zombie", CombatController.computeMostFrequentEnemy(log));
    }

    @Test
    void tieBreaksFavorsFirstAppearance() {
        List<String> log = List.of("creeper", "zombie", "creeper", "zombie");
        // creeper가 먼저 등장 → creeper 우선
        assertEquals("creeper", CombatController.computeMostFrequentEnemy(log));
    }

    @Test
    void singleEntryReturnsItself() {
        assertEquals("skeleton", CombatController.computeMostFrequentEnemy(List.of("skeleton")));
    }
}
```

---

## [B] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX1 Phase 21 완료 업데이트.

---

## 체크리스트

- [ ] [A] computeMostFrequentEnemy + CombatMemoryLearningTest
- [ ] [B] `./gradlew test` 전체 통과

**예상 시간**: 20-25분
