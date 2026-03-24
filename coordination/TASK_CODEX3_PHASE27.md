# CODEX3 Phase 27 작업 지시서 (50-70분)

**담당 도메인**: 건설 (BuildController) + 관찰 (ObservationReportHandler) + AgentContextBuilder
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙 (반드시 준수)

- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- **RegistryLexicon**에 한국어 구문 목록 추가 금지.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "buildResultCode\|isBuildComplete\|setResultSummary\|resultSummary" \
  src/main/java/dev/aicompanion/mod/build/BuildController.java \
  src/main/java/dev/aicompanion/mod/task/CompanionTask.java \
  src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java | head -15
```

Phase 23 완료 확인: `buildResultCode`, `isBuildComplete` static 메서드 존재.

---

## 작업 개요

Phase 23에서 만든 `buildResultCode` / `isBuildComplete`가 **`CompanionTask.setResultSummary()`와 연결되지 않았다**.
또한 `AgentContextBuilder`의 `last_result` 필드가 `resultSummary`를 정확히 포함하지 않는다.
이번 Phase는 BuildController → CompanionTask → AgentContextBuilder까지 end-to-end로 연결하고,
ObservationReportHandler의 엔티티 분류 출력을 개선한다.

---

## [A] 파일 먼저 읽기

다음 파일을 전부 읽고 로직을 파악한 뒤 수정에 들어갈 것:

1. `src/main/java/dev/aicompanion/mod/build/BuildController.java` — 전체
   - 건설 완료/중단 경로를 찾아라 (작업 완료 시점, abort 시점)
   - `CompanionTask`를 어떻게 참조하는지 확인
2. `src/main/java/dev/aicompanion/mod/task/CompanionTask.java` — 전체
   - `setResultSummary()` 시그니처 확인
   - `markCompleted()`, `markFailed()` 내부 확인
3. `src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java` — 전체
   - `appendLastActionContext()` 또는 `last_result` 필드 생성 로직 확인
4. `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java` — 전체
   - `formatEntityBreakdown()` 또는 엔티티 분류 메서드 확인

---

## [B] BuildController → CompanionTask.resultSummary 연결

### B-1. 건설 완료 시 resultSummary 설정

BuildController에서 건설 작업이 완료되는 시점을 찾아 `buildResultCode()` 결과를 `setResultSummary()`에 넘긴다.

BuildController가 `CompanionTask`에 접근하는 방법을 확인한 뒤 (직접 필드, 또는 companion에서 조회):

```java
// 건설 완료 시
int placed = /* 실제 배치된 블록 수 */;
int total  = /* 목표 블록 수 */;
String code = buildResultCode(placed, total, false);
currentTask.setResultSummary(code);
currentTask.markCompleted();
```

### B-2. 건설 중단 시 resultSummary 설정

abort/실패 경로에서도 동일하게 처리:

```java
// 건설 중단 시
String code = buildResultCode(placed, total, true);
currentTask.setResultSummary(code);
currentTask.markFailed("obstacle_abort");
```

---

## [C] AgentContextBuilder: resultSummary → last_result 반영

`AgentContextBuilder.java`에서 `last_result` 또는 `appendLastActionContext()`를 찾아,
가장 최근 terminal CompanionTask의 `getResultSummary()`가 JSON에 포함되도록 수정.

현재 `last_result` 필드가 단순 문자열이라면 아래 로직을 추가/수정:

```java
// appendLastActionContext 또는 last_result 빌드 부분
String lastResult = "";
if (companion.getTaskQueue() != null) {
    lastResult = companion.getTaskQueue().lastTerminalTask()
        .flatMap(t -> java.util.Optional.ofNullable(t.getResultSummary()))
        .orElse("");
}
// lastResult가 비어있지 않으면 JSON에 포함
if (!lastResult.isBlank()) {
    json.addProperty("last_result", lastResult);
}
```

`lastTerminalTask()` 메서드가 `CompanionTaskQueue`에 없으면 추가:

```java
/**
 * 가장 최근에 완료/실패/취소된 작업을 반환.
 */
public java.util.Optional<CompanionTask> lastTerminalTask() {
    // 내부 구현은 기존 CompanionTaskQueue 구조에 맞게 작성
}
```

---

## [D] ObservationReportHandler: 엔티티 분류 개선

`ObservationReportHandler.java`에서 엔티티 보고 부분을 찾아, 엔티티를 종류별로 분류하는 helper를 추가하고 실제 보고에 연결한다.

```java
/**
 * 엔티티 ID를 적대/중립/수동/보스 카테고리로 분류.
 * @return "hostile" | "neutral" | "passive" | "boss"
 */
static String categorizeEntityType(String entityId) {
    if (entityId == null) return "passive";
    String lower = entityId.toLowerCase(java.util.Locale.ROOT).replace("minecraft:", "");
    // 보스
    if (lower.equals("ender_dragon") || lower.equals("wither") || lower.equals("elder_guardian")) return "boss";
    // 적대
    if (lower.contains("zombie") || lower.contains("skeleton") || lower.contains("creeper")
            || lower.contains("spider") || lower.contains("enderman") || lower.contains("witch")
            || lower.contains("pillager") || lower.contains("slime") || lower.contains("phantom")
            || lower.contains("guardian") || lower.contains("blaze") || lower.contains("ghast")) return "hostile";
    // 중립
    if (lower.contains("wolf") || lower.contains("bee") || lower.contains("polar_bear")
            || lower.contains("llama") || lower.contains("trader_llama")) return "neutral";
    // 기본: 수동
    return "passive";
}

/**
 * 엔티티 목록을 카테고리별로 집계해 보고 문자열 반환.
 * 예: "hostile:3(zombie×2,creeper×1) passive:2(cow×2)"
 */
static String formatEntityBreakdown(java.util.List<String> entityIds) {
    java.util.Map<String, java.util.Map<String, Integer>> byCategory = new java.util.LinkedHashMap<>();
    for (String id : entityIds) {
        String cat = categorizeEntityType(id);
        byCategory.computeIfAbsent(cat, k -> new java.util.LinkedHashMap<>())
                  .merge(id.replace("minecraft:", ""), 1, Integer::sum);
    }
    if (byCategory.isEmpty()) return "nearby:none";
    StringBuilder sb = new StringBuilder();
    byCategory.forEach((cat, counts) -> {
        if (!sb.isEmpty()) sb.append(' ');
        sb.append(cat).append(':').append(counts.values().stream().mapToInt(i -> i).sum());
        sb.append('(');
        counts.forEach((type, cnt) -> sb.append(type).append('×').append(cnt).append(','));
        if (sb.charAt(sb.length() - 1) == ',') sb.deleteCharAt(sb.length() - 1);
        sb.append(')');
    });
    return sb.toString();
}
```

이 메서드를 실제 `ObservationReportHandler`의 적 카운트 보고 경로에 연결한다.

---

## [E] 테스트

파일: `src/test/java/dev/aicompanion/mod/build/BuildResultIntegrationTest.java` (새로 생성)

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class BuildResultIntegrationTest {

    @Test
    void completeCodeContainsPlacedCount() {
        String code = BuildController.buildResultCode(10, 10, false);
        assertEquals("build:complete:10", code);
        assertTrue(BuildController.isBuildComplete(code));
    }

    @Test
    void partialCodeNotComplete() {
        String code = BuildController.buildResultCode(5, 10, false);
        assertEquals("build:partial:5/10", code);
        assertFalse(BuildController.isBuildComplete(code));
    }

    @Test
    void abortedCodeNotComplete() {
        String code = BuildController.buildResultCode(3, 10, true);
        assertEquals("build:aborted:3/10", code);
        assertFalse(BuildController.isBuildComplete(code));
    }
}
```

파일: `src/test/java/dev/aicompanion/mod/observation/EntityBreakdownTest.java` (새로 생성)

```java
package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

final class EntityBreakdownTest {

    @Test
    void zombieIsHostile() {
        assertEquals("hostile", ObservationReportHandler.categorizeEntityType("minecraft:zombie"));
    }

    @Test
    void cowIsPassive() {
        assertEquals("passive", ObservationReportHandler.categorizeEntityType("minecraft:cow"));
    }

    @Test
    void witherIsBoss() {
        assertEquals("boss", ObservationReportHandler.categorizeEntityType("minecraft:wither"));
    }

    @Test
    void wolfIsNeutral() {
        assertEquals("neutral", ObservationReportHandler.categorizeEntityType("minecraft:wolf"));
    }

    @Test
    void nullIsPassive() {
        assertEquals("passive", ObservationReportHandler.categorizeEntityType(null));
    }

    @Test
    void breakdownGroupsByCategory() {
        List<String> entities = List.of(
            "minecraft:zombie", "minecraft:zombie", "minecraft:creeper", "minecraft:cow"
        );
        String result = ObservationReportHandler.formatEntityBreakdown(entities);
        assertTrue(result.contains("hostile:3"), "hostile 3마리");
        assertTrue(result.contains("passive:1"), "passive 1마리");
    }

    @Test
    void emptyListReturnsNone() {
        assertEquals("nearby:none", ObservationReportHandler.formatEntityBreakdown(List.of()));
    }
}
```

---

## [F] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX3 Phase 27 완료 업데이트.

---

## 체크리스트

- [x] [A] BuildController.java / CompanionTask.java / AgentContextBuilder.java / ObservationReportHandler.java 전체 파악
- [x] [B-1] BuildController 완료 시점에서 `buildResultCode()` → `setResultSummary()` 호출 연결
- [x] [B-2] BuildController 중단 시점에서 `buildResultCode(aborted=true)` → `setResultSummary()` 호출 연결
- [x] [C] `AgentContextBuilder`의 `last_result`가 최근 terminal task의 `getResultSummary()`를 반영하도록 수정
- [x] [D] `categorizeEntityType` + `formatEntityBreakdown` 추가, 실제 관찰 보고 경로에 연결
- [ ] [E] `BuildResultIntegrationTest` 3개 + `EntityBreakdownTest` 7개 전부 통과
- [ ] [F] 전체 빌드 통과

**예상 시간**: 50-70분
