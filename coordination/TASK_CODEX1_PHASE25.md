# CODEX1 Phase 25 작업 지시서 (50-70분)

**담당 도메인**: 전투 (CombatController) + 뇌 (CompanionBrain)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙 (반드시 준수)

- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- **RegistryLexicon**에 한국어 구문 목록 추가 금지.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "computeMostFrequentEnemy\|isCombatStateClean\|computeThreatScore" \
  src/main/java/dev/aicompanion/mod/combat/CombatController.java | head -10
```

Phase 21 완료 확인: `computeMostFrequentEnemy` static 메서드 존재.

---

## 작업 개요

Phase 21에서 만든 `computeMostFrequentEnemy` helper가 **런타임 전투 루프와 전혀 연결되지 않았다**.
이번 Phase는 이 helper를 실제 전투 우선순위와 기억 저장에 end-to-end로 연결한다.

추가로 `CompanionBrain.java` 92번 라인의 설계 위반 한국어 하드코딩을 제거한다.

---

## [A] CombatController에서 파일 먼저 읽기

다음 파일을 전부 읽고 로직을 파악한 뒤 수정에 들어갈 것:

1. `src/main/java/dev/aicompanion/mod/combat/CombatController.java` — 전체 (타겟 선택 로직, tick(), 전투 종료 경로 파악)
2. `src/main/java/dev/aicompanion/mod/memory/MemorySystem.java` — `record()`, `getRecentEventsByType()` API 파악
3. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` — 92라인 확인

---

## [B] 전투 기억 학습: computeMostFrequentEnemy 런타임 연결

### B-1. 전투 종료 시 적 유형 메모리 태그 저장

`CombatController.java`에서 전투 완료/실패 로직이 `MemoryEventType.COMBAT`을 기록하는 경로를 찾아서,
`computeMostFrequentEnemy`로 계산한 최빈 적 유형을 이벤트 요약(summary)에 포함시킨다.

기존 코드에서 `MemoryEventType.COMBAT` 기록 호출을 찾아 아래와 같이 개선:

```java
// 기존: companion.getMemorySystem().record(MemoryEventType.COMBAT, "전투 완료", ...)
// 수정: mostFrequentEnemy를 summary에 포함
String mostFrequent = computeMostFrequentEnemy(enemyTypeLog);
String summary = mostFrequent.isEmpty()
    ? "combat:complete"
    : "combat:complete:most=" + mostFrequent;
companion.getMemorySystem().record(MemoryEventType.COMBAT, summary, importance,
    companion.getWorld().getTime(), companion.getBlockPos());
```

**enemyTypeLog**: 현재 전투 세션의 적 유형을 추적하는 리스트.
기존에 없다면 `CombatController` 필드로 `private final List<String> currentSessionEnemyLog = new ArrayList<>();`를 추가하고,
타겟을 공격할 때마다 적 유형을 append한다. 전투 종료 시 clear.

### B-2. 타겟 선택에서 최빈 적 우선순위 가중치 적용

`selectTarget()` 또는 위협 점수 계산 로직에서, `MemorySystem`의 최근 COMBAT 이벤트에서
`most=XXXX` 태그를 파싱해 해당 적 유형에 점수 +25를 부여:

```java
/**
 * 기억에서 가장 자주 마주쳤던 적 유형을 추출.
 * COMBAT 이벤트 summary에서 "most=zombie" 형식의 태그를 파싱한다.
 */
static String extractMostFrequentEnemyFromMemory(java.util.List<String> combatSummaries) {
    return combatSummaries.stream()
        .filter(s -> s.contains("most="))
        .map(s -> s.substring(s.indexOf("most=") + 5))
        .findFirst()
        .orElse("");
}
```

위협 점수 계산 시 (`computeThreatScore` 또는 타겟 우선순위 정렬):
```java
// 기억 기반 우선순위 가중치 적용
String memoryFavorite = extractMostFrequentEnemyFromMemory(recentCombatSummaries);
if (!memoryFavorite.isEmpty() && entityType.contains(memoryFavorite)) {
    score += 25;
}
```

---

## [C] CompanionBrain 하드코딩 제거

`src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java` 92라인:

```java
// ❌ 수정 전
owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 전투 끝났어요. 주변 살피고 있을게요."), false);

// ✅ 수정 후: 자연어 문자열 제거, 상태 알림은 CombatController가 담당하게 함
// 이 sendMessage 호출 전체를 제거 (전투 종료 알림은 CombatController의 상태 코드로 이미 처리됨)
```

---

## [D] 테스트

파일: `src/test/java/dev/aicompanion/mod/combat/CombatMemoryIntegrationTest.java` (새로 생성)

```java
package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

final class CombatMemoryIntegrationTest {

    @Test
    void extractsMostFrequentEnemyFromCombatSummaries() {
        List<String> summaries = List.of(
            "combat:complete:most=zombie",
            "combat:complete:most=creeper",
            "combat:complete"
        );
        assertEquals("zombie", CombatController.extractMostFrequentEnemyFromMemory(summaries));
    }

    @Test
    void returnsEmptyWhenNoMostTag() {
        List<String> summaries = List.of("combat:complete", "combat:failed");
        assertEquals("", CombatController.extractMostFrequentEnemyFromMemory(summaries));
    }

    @Test
    void returnsEmptyForEmptyList() {
        assertEquals("", CombatController.extractMostFrequentEnemyFromMemory(List.of()));
    }

    @Test
    void combatSummaryContainsMostFrequentEnemy() {
        // computeMostFrequentEnemy → summary 포함 검증
        List<String> log = List.of("zombie", "zombie", "creeper");
        String mostFrequent = CombatController.computeMostFrequentEnemy(log);
        String summary = mostFrequent.isEmpty()
            ? "combat:complete"
            : "combat:complete:most=" + mostFrequent;
        assertTrue(summary.contains("most=zombie"));
    }

    @Test
    void tieBreakInSummaryFavorsFirstAppearance() {
        List<String> log = List.of("skeleton", "zombie", "skeleton", "zombie");
        String mostFrequent = CombatController.computeMostFrequentEnemy(log);
        assertEquals("skeleton", mostFrequent);
        assertTrue(("combat:complete:most=" + mostFrequent).contains("skeleton"));
    }

    @Test
    void emptyLogProducesCleanSummary() {
        String mostFrequent = CombatController.computeMostFrequentEnemy(List.of());
        String summary = mostFrequent.isEmpty() ? "combat:complete" : "combat:complete:most=" + mostFrequent;
        assertEquals("combat:complete", summary);
        assertFalse(summary.contains("most="));
    }
}
```

기존 `CombatMemoryLearningTest`(Phase 21)가 여전히 통과하는지 확인할 것.

---

## [E] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX1 Phase 25 완료 업데이트.

---

## 체크리스트

- [x] [A] CombatController.java / MemorySystem.java / CompanionBrain.java 전체 파악
- [x] [B-1] 전투 종료 시 `combat:complete:most=XXXX` 형식으로 메모리 기록
- [x] [B-2] `extractMostFrequentEnemyFromMemory` 추가 + 타겟 선택 가중치 +25 연결
- [x] [C] CompanionBrain 92라인 한국어 하드코딩 제거
- [x] [D] `CombatMemoryIntegrationTest` 6개 테스트 모두 통과
- [x] [E] 전체 빌드 통과

**예상 시간**: 50-70분
