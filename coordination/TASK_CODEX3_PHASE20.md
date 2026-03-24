# CODEX3 Phase 20 작업 지시서 (25-35분)

**담당 도메인**: 건축 (BuildController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## ⚠️ NLU 황금 테스트셋 작성 규칙 (필독)

**수량/숫자가 포함된 표현을 RegistryLexicon에 키워드로 추가하는 것은 설계 위반입니다.**

| ❌ 금지 | ✅ 올바른 방식 |
|---------|--------------|
| `"블록 10개 놔줘"` → RegistryLexicon keyword | `"놔줘"`, `"설치"` → 어근 패턴만 |
| 특정 수량 포함 전체 문장을 keyword로 등록 | 핵심 동사/명사 어근만 등록, 수량은 SlotExtractor 담당 |

RegistryLexicon에는 **동사 어근 + 명사 어근** 조합 패턴만 추가하세요.

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "classifyThreatLevel\|matchesPhase19BuildGoldenExamples" src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java | head -5
```

Phase 19 완료 확인:
- `classifyThreatLevel` + `ObservationThreatLevelTest` 통과
- `matchesPhase19BuildGoldenExamples` 통과

---

## [A] 건설 장애물 처리 강화

파일: `src/main/java/dev/aicompanion/mod/build/BuildController.java`

### 목표
같은 좌표에서 5회 연속 블록 배치 실패 시 해당 위치를 건너뛰는 헬퍼 추가.

### 구현

```java
private static final int MAX_CONSECUTIVE_FAILURES = 5;

static boolean shouldSkipPosition(int consecutiveFailures) {
    return consecutiveFailures >= MAX_CONSECUTIVE_FAILURES;
}

static int incrementFailureCount(int current, boolean failed) {
    return failed ? current + 1 : 0;
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/build/BuildControllerObstacleTest.java` (새로 생성)

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class BuildControllerObstacleTest {
    @Test
    void skipsPositionAfterFiveFailures() {
        assertTrue(BuildController.shouldSkipPosition(5));
        assertTrue(BuildController.shouldSkipPosition(10));
    }

    @Test
    void doesNotSkipBeforeFiveFailures() {
        assertFalse(BuildController.shouldSkipPosition(0));
        assertFalse(BuildController.shouldSkipPosition(4));
    }

    @Test
    void incrementResetsOnSuccess() {
        assertEquals(3, BuildController.incrementFailureCount(2, true));
        assertEquals(0, BuildController.incrementFailureCount(4, false));
    }
}
```

---

## [B] NLU 황금 테스트셋: 건축 +5개

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase20BuildGoldenExamples() {
    assertIntent("여기 블록 없애줘", "clear_area");
    assertIntent("청사진으로 다시 지어줘", "build_from_blueprint");
    assertIntent("다리 만들어줘", "bridge_gap");
    assertIntent("울타리 둘러줘", "wall_or_fence");
    assertIntent("부서진 벽 고쳐줘", "repair_damage");
}
```

---

## [C] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX3 Phase 20 완료 업데이트.

---

## 체크리스트

- [x] [A] shouldSkipPosition / incrementFailureCount + BuildControllerObstacleTest
- [x] [B] matchesPhase20BuildGoldenExamples (NluGoldenSetTest)
- [ ] [C] `./gradlew test` 전체 통과

**예상 시간**: 25-30분
