# CODEX3 Phase 15+16 작업 지시서 (50-70분)

**담당 도메인**: 건설/관찰 (BuildController, ObservationReportHandler, ContextResolver)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "formatThreatLevelTag\|formatEntityBreakdown\|trackAndCheckBlockFailure\|trackBlockFailureForTest" src/main/java/dev/aicompanion/mod/build/BuildController.java src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java | head -15
grep -n "matchesPhase13BuildGoldenExamples" src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java | head -5
```

Phase 13+14 완료 확인:
- `trackBlockFailureForTest` (5회 연속 실패 감지) 구현
- `formatThreatLevelTag`, `formatEntityBreakdown` 구현
- `ObservationReportHandlerPhase13Test` 통과
- `MemorySystemNbtTest` POI round-trip 통과

---

## [A] 청사진 NBT 영속성: CompanionEntity read/write 연결

파일: `src/main/java/dev/aicompanion/mod/build/BuildController.java`

### 목표
서버 재시작 후에도 저장된 청사진이 유지되도록 NBT 직렬화/역직렬화 연결.

### 구현

```java
// Blueprint 목록을 NbtCompound로 직렬화
public NbtCompound serializeBlueprintsToNbt() {
    NbtCompound nbt = new NbtCompound();
    NbtList list = new NbtList();
    for (Map.Entry<String, Blueprint> entry : this.blueprintRegistry.entrySet()) {
        NbtCompound bp = new NbtCompound();
        bp.putString("label", entry.getKey());
        NbtList offsets = new NbtList();
        for (BlockPos pos : entry.getValue().offsets()) {
            NbtCompound posNbt = new NbtCompound();
            posNbt.putInt("x", pos.getX());
            posNbt.putInt("y", pos.getY());
            posNbt.putInt("z", pos.getZ());
            offsets.add(posNbt);
        }
        bp.put("offsets", offsets);
        list.add(bp);
    }
    nbt.put("blueprints", list);
    return nbt;
}

public void deserializeBlueprintsFromNbt(NbtCompound nbt) {
    if (!nbt.contains("blueprints")) return;
    NbtList list = nbt.getList("blueprints", NbtElement.COMPOUND_TYPE);
    for (int i = 0; i < list.size(); i++) {
        NbtCompound bp = list.getCompound(i);
        String label = bp.getString("label");
        NbtList offsets = bp.getList("offsets", NbtElement.COMPOUND_TYPE);
        List<BlockPos> posList = new ArrayList<>();
        for (int j = 0; j < offsets.size(); j++) {
            NbtCompound p = offsets.getCompound(j);
            posList.add(new BlockPos(p.getInt("x"), p.getInt("y"), p.getInt("z")));
        }
        this.blueprintRegistry.put(label, new Blueprint(label, posList, null));
    }
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/build/BuildControllerNbtTest.java` (새로 생성)

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import java.util.List;

final class BuildControllerNbtTest {
    @Test
    void blueprintSurvivesNbtRoundTrip() {
        BuildController bc = new BuildController();
        List<BlockPos> offsets = List.of(
            new BlockPos(0, 0, 0), new BlockPos(1, 0, 0), new BlockPos(2, 0, 0)
        );
        bc.saveBlueprint("test_house", offsets);

        NbtCompound nbt = bc.serializeBlueprintsToNbt();
        BuildController bc2 = new BuildController();
        bc2.deserializeBlueprintsFromNbt(nbt);

        Blueprint loaded = bc2.loadBlueprint("test_house");
        assertNotNull(loaded);
        assertEquals(3, loaded.offsets().size());
    }
}
```

---

## [B] 수리 스캔 주기 최적화: 20틱 쿨다운

파일: `src/main/java/dev/aicompanion/mod/build/BuildController.java`

### 목표
`scanForMissingBlocks` 를 매 틱 대신 20틱(1초)마다 실행.

### 구현

```java
private int repairScanCooldown = 0;
private static final int REPAIR_SCAN_INTERVAL = 20;

// repair 처리 tick() 내:
if (this.repairScanCooldown > 0) {
    this.repairScanCooldown--;
    return; // 쿨다운 중 스킵
}
this.repairScanCooldown = REPAIR_SCAN_INTERVAL;
// ... 기존 scanForMissingBlocks 호출
```

### 테스트 헬퍼 + 테스트
```java
static boolean shouldRunRepairScanForTest(int cooldown) {
    return cooldown <= 0;
}
```

파일: `src/test/java/dev/aicompanion/mod/build/BuildControllerRepairTest.java` 에 추가:
```java
@Test
void repairScanSkippedDuringCooldown() {
    assertFalse(BuildController.shouldRunRepairScanForTest(5));
    assertFalse(BuildController.shouldRunRepairScanForTest(1));
    assertTrue(BuildController.shouldRunRepairScanForTest(0));
}
```

---

## [C] CompanionTask.resultSummary → AgentLoop 피드백 연결

파일: `src/main/java/dev/aicompanion/mod/agent/AgentLoop.java` (또는 AgentContextBuilder)

### 목표
`TODO(CODEX3→LEAD)` 주석이 있는 resultSummary 피드백 루프를 실제로 연결.

### 현재 상태 확인
```bash
grep -n "resultSummary\|TODO.*CODEX3" src/main/java/dev/aicompanion/mod/agent/AgentLoop.java src/main/java/dev/aicompanion/mod/agent/AgentContextBuilder.java 2>/dev/null | head -10
```

### 구현
`AgentContextBuilder` 에서 `last_action_result` 에 실제 `resultSummary` 삽입:
```java
// buildContext() 내:
CompanionTask lastTask = companion.getCompanionTaskQueue().getLastCompleted();
if (lastTask != null && lastTask.resultSummary() != null) {
    context.addProperty("last_action_result", lastTask.resultSummary());
} else {
    context.addProperty("last_action_result", "없음");
}
```

---

## [D] 관찰 보고 발화 다양성 5종

파일: `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java`

### 목표
관찰 완료 후 보고 멘트를 5종 중 하나로 변경.

### 구현

```java
private static final String[] OBSERVATION_COMPLETE_MESSAGES = {
    "주변 상황 확인했어요.",
    "스캔 완료했습니다!",
    "주변을 살펴봤어요.",
    "관찰 보고 준비됐어요.",
    "주위 상황 파악 완료!"
};

static String pickObservationCompleteMessage(int seed) {
    return OBSERVATION_COMPLETE_MESSAGES[Math.abs(seed) % OBSERVATION_COMPLETE_MESSAGES.length];
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/observation/ObservationReportHandlerVarietyTest.java` (새로 생성)

```java
package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class ObservationReportHandlerVarietyTest {
    @Test
    void observationCompleteHasFiveVariants() {
        Set<String> messages = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            messages.add(ObservationReportHandler.pickObservationCompleteMessage(i));
        }
        assertEquals(5, messages.size());
    }
}
```

---

## [E] 건설 NLU 추가 +8개

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 추가 표현

```java
// 건설 일반
"지붕 올려줘", "바닥 깔아줘", "창문 만들어줘", "문 달아줘",
// 수리
"균열 수리해줘", "부서진 곳 고쳐줘",
// 해체
"여기 블록 없애줘", "이 구조물 철거해줘"
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java` 에 추가:

```java
@Test
void matchesPhase15BuildGoldenExamples() {
    assertIntent("지붕 올려줘", "build_structure");
    assertIntent("바닥 깔아줘", "build_structure");
    assertIntent("창문 만들어줘", "build_structure");
    assertIntent("문 달아줘", "build_structure");
    assertIntent("균열 수리해줘", "repair_damage");
    assertIntent("부서진 곳 고쳐줘", "repair_damage");
    assertIntent("여기 블록 없애줘", "dig_area");
    assertIntent("이 구조물 철거해줘", "dig_area");
}
```

---

## [F] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

모든 테스트 통과 후:
- `coordination/STATE.md` CODEX3 Phase 15+16 완료 업데이트

---

## 체크리스트

- [x] [A] 청사진 NBT 직렬화/역직렬화 + BuildControllerNbtTest
- [x] [B] 수리 스캔 20틱 쿨다운 + shouldRunRepairScanForTest
- [x] [C] AgentContextBuilder last_action_result ← resultSummary 실제 연결
- [x] [D] 관찰 발화 5종 pickObservationCompleteMessage + ObservationReportHandlerVarietyTest
- [x] [E] 건설 NLU +8개 + matchesPhase15BuildGoldenExamples
- [ ] [F] `./gradlew test` 전체 통과

**예상 시간**: 55-65분
