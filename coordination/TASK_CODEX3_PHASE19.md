# CODEX3 Phase 19 작업 지시서 (25-35분)

**담당 도메인**: 건축/관찰 (BuildController, ObservationReportHandler)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "matchesSaveBlueprint\|matchesRepairDamage\|matchesBuildStructure" src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java | head -5
```

Phase 17+18 완료 확인:
- `RegistryLexicon.matchesSaveBlueprint/RepairDamage/BuildStructure/DigArea` 추가 완료
- `ObservationReportHandler` 자연어 발화 제거 완료

---

## [A] ObservationReportHandler 위협 보고 개선

파일: `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java`

### 목표
적 수에 따라 위협 레벨을 `[정상]` / `[주의]` / `[위험]` / `[긴박]`으로 분류하는 헬퍼 추가.

### 구현

```java
static String classifyThreatLevel(int hostileCount) {
    if (hostileCount == 0)  return "[정상]";
    if (hostileCount <= 2)  return "[주의]";
    if (hostileCount <= 5)  return "[위험]";
    return "[긴박]";
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/observation/ObservationThreatLevelTest.java` (새로 생성)

```java
package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class ObservationThreatLevelTest {
    @Test
    void zeroHostilesIsNormal() {
        assertEquals("[정상]", ObservationReportHandler.classifyThreatLevel(0));
    }

    @Test
    void oneOrTwoIsCaution() {
        assertEquals("[주의]", ObservationReportHandler.classifyThreatLevel(1));
        assertEquals("[주의]", ObservationReportHandler.classifyThreatLevel(2));
    }

    @Test
    void threeToFiveIsDanger() {
        assertEquals("[위험]", ObservationReportHandler.classifyThreatLevel(3));
        assertEquals("[위험]", ObservationReportHandler.classifyThreatLevel(5));
    }

    @Test
    void sixPlusIsCritical() {
        assertEquals("[긴박]", ObservationReportHandler.classifyThreatLevel(6));
        assertEquals("[긴박]", ObservationReportHandler.classifyThreatLevel(100));
    }
}
```

---

## [B] NLU 황금 테스트셋: 건축 +5개

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase19BuildGoldenExamples() {
    assertIntent("벽 세워줘", "build_structure");
    assertIntent("지붕 올려줘", "build_structure");
    assertIntent("구멍 막아줘", "repair_damage");
    assertIntent("주변 적 몇 마리야", "count_entities");
    assertIntent("이 구조물 저장해", "save_blueprint");
}
```

---

## [C] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX3 Phase 19 완료 업데이트.

---

## 체크리스트

- [x] [A] classifyThreatLevel + ObservationThreatLevelTest
- [x] [B] matchesPhase19BuildGoldenExamples (NluGoldenSetTest)
- [ ] [C] `./gradlew test` 전체 통과

**예상 시간**: 25-30분
