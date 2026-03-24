# CODEX3 Phase 13+14 작업 지시서 (50-70분)

**담당 도메인**: 건설/관찰 (BuildController, DigController, ObservationReportHandler)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "saveBlueprint\|loadBlueprint\|applyBlueprintAt\|scanForMissingBlocks" src/main/java/dev/aicompanion/mod/build/BuildController.java | head -15
grep -n "formatEntityBreakdown\|formatEntityCountReport" src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java | head -10
```

Phase 11+12 완료 확인:
- `saveBlueprint`, `loadBlueprint`, `applyBlueprintAt` 구현
- `scanForMissingBlocks` 정적 메서드 (BlockState, string 버전 모두)
- `BuildControllerBlueprintTest`, `BuildControllerRepairTest` 통과
- `ObservationReportHandler.formatEntityCountReport` 구현

---

## [A] 건설 장애물 처리 강화: 연속 실패 감지

파일: `src/main/java/dev/aicompanion/mod/build/BuildController.java`

### 목표
같은 위치에 5회 연속 블록 배치 실패 시 → 건설 중단 + 주인 알림

### 구현

필드 추가:
```java
private int consecutiveBlockFailures = 0;
private BlockPos lastFailedPos = null;
private static final int MAX_CONSECUTIVE_BLOCK_FAILURES = 5;
```

블록 배치 실패 처리 부분에 추가:
```java
private boolean trackAndCheckBlockFailure(BlockPos pos) {
    if (pos.equals(this.lastFailedPos)) {
        this.consecutiveBlockFailures++;
    } else {
        this.lastFailedPos = pos.toImmutable();
        this.consecutiveBlockFailures = 1;
    }
    return this.consecutiveBlockFailures >= MAX_CONSECUTIVE_BLOCK_FAILURES;
}
```

빌드 틱에 통합:
```java
if (trackAndCheckBlockFailure(next.offset())) {
    failBuild(companion, next.offset(), "연속 " + MAX_CONSECUTIVE_BLOCK_FAILURES + "회 블록 배치 실패로 건설 중단 (skipped obstacle)");
    return;
}
```

테스트 헬퍼:
```java
static boolean trackBlockFailureForTest(int consecutiveCount, int threshold) {
    return consecutiveCount >= threshold;
}
```

### 테스트 추가
파일: `src/test/java/dev/aicompanion/mod/build/BuildControllerBlueprintTest.java` 에 메서드 추가:

```java
@Test
void abortsBuildAfterMaxConsecutiveBlockFailures() {
    assertTrue(BuildController.trackBlockFailureForTest(5, 5));
    assertFalse(BuildController.trackBlockFailureForTest(4, 5));
}
```

---

## [B] ObservationReportHandler: [위험] 태그 + 엔티티 분류 출력

파일: `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java`

### B-1. [위험] 태그 추가

```java
public static String formatThreatLevelTag(int hostileCount) {
    if (hostileCount >= 5) return "[위험] ";
    if (hostileCount >= 3) return "[주의] ";
    return "";
}
```

### B-2. formatEntityBreakdown 구현

이미 있다면 확인, 없으면 추가:
```java
public static String formatEntityBreakdown(List<String> entityIds) {
    if (entityIds == null || entityIds.isEmpty()) return "주변에 몹 없음";
    Map<String, Long> counts = entityIds.stream()
        .collect(java.util.stream.Collectors.groupingBy(
            id -> id,
            java.util.stream.Collectors.counting()
        ));
    // 적대적 몹과 비적대적 몹 분리
    List<String> hostileParts = new ArrayList<>();
    List<String> passiveParts = new ArrayList<>();
    counts.entrySet().stream()
        .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
        .forEach(e -> {
            String name = displayEntityName(e.getKey());
            String part = name + " " + e.getValue() + "마리";
            if (RegistryLexicon.isHostile(e.getKey())) {
                hostileParts.add(part);
            } else {
                passiveParts.add(part);
            }
        });
    StringBuilder sb = new StringBuilder();
    if (!hostileParts.isEmpty()) {
        sb.append(formatThreatLevelTag((int) entityIds.stream().filter(RegistryLexicon::isHostile).count()));
        sb.append("적: ").append(String.join(", ", hostileParts));
    }
    if (!passiveParts.isEmpty()) {
        if (sb.length() > 0) sb.append(" / ");
        sb.append("비적대: ").append(String.join(", ", passiveParts));
    }
    return sb.toString();
}
```

### B-3. 테스트
파일: `src/test/java/dev/aicompanion/mod/observation/ObservationReportHandlerPhase13Test.java` (새로 생성)

```java
package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ObservationReportHandlerPhase13Test {
    @Test
    void addsWarningTagWhenFiveOrMoreHostiles() {
        String tag = ObservationReportHandler.formatThreatLevelTag(5);
        assertTrue(tag.contains("[위험]"), tag);
    }

    @Test
    void addsAttentionTagForThreeOrFourHostiles() {
        String tag = ObservationReportHandler.formatThreatLevelTag(3);
        assertTrue(tag.contains("[주의]"), tag);
    }

    @Test
    void noTagForTwoOrFewerHostiles() {
        assertEquals("", ObservationReportHandler.formatThreatLevelTag(2));
        assertEquals("", ObservationReportHandler.formatThreatLevelTag(0));
    }

    @Test
    void entityBreakdownSeparatesHostileFromPassive() {
        String report = ObservationReportHandler.formatEntityBreakdown(
            List.of("zombie", "zombie", "cow", "skeleton")
        );
        assertTrue(report.contains("좀비"), report);
        assertTrue(report.contains("소"), report);
    }
}
```

---

## [C] ContextResolver "아까 그 위치" 연결 강화

파일: `src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java`

### 목표
`resolveRememberedReference("아까 그 위치", ...)` 가 실제 MemorySystem POI를 조회하도록 연결.

### 현재 상태 확인
```bash
grep -n "아까 그 위치\|resolveLatestPointOfInterestPosition\|snapshotPointsOfInterest" src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java | head -10
```

Phase 11에서 이미 구현됐을 수 있음. `resolveLatestPointOfInterestPosition` 이 없으면:

```java
public static BlockPos resolveLatestPointOfInterestPosition(List<PointOfInterestMemory> pois) {
    if (pois == null || pois.isEmpty()) return null;
    return pois.stream()
        .max(Comparator.comparingLong(PointOfInterestMemory::lastSeen))
        .map(PointOfInterestMemory::position)
        .orElse(null);
}
```

### 테스트 확인
`BuildObserveIntegrationTest.recentPoiFeedsBackIntoRecentLocationResolution` 가 이미 통과하고 있음 확인:
```bash
./gradlew test --tests "BuildObserveIntegrationTest.recentPoiFeedsBackIntoRecentLocationResolution"
```

---

## [D] BuildController 건설 완료 MemorySystem 기록

파일: `src/main/java/dev/aicompanion/mod/build/BuildController.java`

### 목표
건설 완료 시 MemorySystem에 구조물 위치 기록.

```java
// completeBuild() 또는 마지막 블록 배치 완료 시:
companion.getMemorySystem().rememberPointOfInterest(
    "structure",
    "건설 완료: " + this.activeSubaction,
    this.anchorPos != null ? this.anchorPos : companion.getBlockPos(),
    companion.getWorld().getTime()
);
companion.getMemorySystem().record(
    MemoryEventType.OBSERVATION,
    "건설 완료: " + this.activeSubaction + " at " + (this.anchorPos != null ? this.anchorPos.toShortString() : "unknown"),
    3,
    companion.getWorld().getTime(),
    this.anchorPos != null ? this.anchorPos : companion.getBlockPos()
);
```

---

## [E] MemorySystem POI NBT round-trip 테스트

파일: `src/test/java/dev/aicompanion/mod/memory/MemorySystemNbtTest.java` (새로 생성 또는 기존 파일 확인)

### 목표
POI를 저장하고 로드했을 때 데이터가 유지되는지 확인.

```java
package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import java.util.List;

final class MemorySystemNbtTest {
    @Test
    void poiSurvivestSnapshotRoundTrip() {
        MemorySystem memory = new MemorySystem();
        memory.rememberPointOfInterest("base", "홈 베이스", new BlockPos(10, 64, 10), 100L);
        memory.rememberPointOfInterest("mine", "광산 입구", new BlockPos(50, 30, 50), 200L);

        List<PointOfInterestMemory> snapshot = memory.snapshotPointsOfInterest();
        assertEquals(2, snapshot.size());

        PointOfInterestMemory base = snapshot.stream()
            .filter(p -> "홈 베이스".equals(p.label()))
            .findFirst()
            .orElseThrow();
        assertEquals(new BlockPos(10, 64, 10), base.position());
        assertEquals(100L, base.lastSeen());
    }

    @Test
    void latestPoiIsReturnedByResolver() {
        MemorySystem memory = new MemorySystem();
        memory.rememberPointOfInterest("a", "구 위치", new BlockPos(1, 64, 1), 10L);
        memory.rememberPointOfInterest("b", "새 위치", new BlockPos(2, 64, 2), 20L);

        BlockPos latest = ContextResolver.resolveLatestPointOfInterestPosition(memory.snapshotPointsOfInterest());
        assertEquals(new BlockPos(2, 64, 2), latest);
    }
}
```

---

## [F] 건설 NLU 표현 강화 +8개

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 추가 표현

```java
// 청사진 관련
"이 집 모양 기억해", "구조물 복사해", "여기 건물 저장해",
// 수리 관련
"여기 고쳐줘", "빠진 블록 채워줘", "구멍 막아줘",
// 건설 일반
"작업대 설치해줘", "침대 여기 놔줘"
```

### 테스트
`NluGoldenSetTest` 에 추가:
```java
@Test
void matchesPhase13BuildGoldenExamples() {
    assertIntent("이 집 모양 기억해", "save_blueprint");
    assertIntent("구조물 복사해", "save_blueprint");
    assertIntent("빠진 블록 채워줘", "repair_damage");
    assertIntent("구멍 막아줘", "repair_damage");
    assertIntent("작업대 설치해줘", "place_utility");
    assertIntent("침대 여기 놔줘", "place_utility");
    assertIntent("여기 고쳐줘", "repair_damage");
    assertIntent("여기 건물 저장해", "save_blueprint");
}
```

---

## [G] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

모든 테스트 통과 후:
- `coordination/STATE.md` CODEX3 Phase 13+14 완료 업데이트

---

## 체크리스트

- [x] [A] 건설 연속 실패 감지 + 테스트
- [x] [B] ObservationReportHandler [위험] 태그 + formatEntityBreakdown + 테스트
- [x] [C] ContextResolver 최근 POI 연결 확인/완성
- [x] [D] BuildController 건설 완료 MemorySystem 기록
- [x] [E] MemorySystemNbtTest POI round-trip + ContextResolver 테스트
- [x] [F] 건설 NLU +8개 + NluGoldenSetTest 추가
- [ ] [G] `./gradlew test` 전체 통과

## 이번 세션 메모

- 구현 완료:
  - `BuildController`에 동일 좌표 5회 연속 배치 실패 추적, 재시도, 중단 메시지 추가
  - 건설 완료 시 `structure` POI 기록과 최근 build 위치 갱신 추가
  - `ObservationReportHandler`에 `[위험]`/`[주의]` 태그와 hostile/passive 분해 보고 연결
  - `ContextResolver.resolveLatestPointOfInterestPosition()`를 null-safe + 최신 시점 우선으로 보강
  - 건설 NLU 표현 8개와 golden set, 대상 테스트 추가
- 검증 보류:
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.Build*" --no-parallel`
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel`
  - sandbox가 Gradle daemon bootstrap socket 생성 자체를 막아 `java.net.SocketException: Operation not permitted`로 시작 단계 실패

**예상 시간**: 55-65분
