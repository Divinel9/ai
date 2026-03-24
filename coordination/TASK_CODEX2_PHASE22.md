# CODEX2 Phase 22 작업 지시서 (25-35분)

**담당 도메인**: 채굴 (DigController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙 (반드시 준수)

- **RegistryLexicon**에 한국어 구문 목록 추가 금지. 동의어→ID 매핑(`resolveEntity` 등)만 허용.
- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용 (`dig:hazard:lava` 등).
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "prefersFortune\|prefersSilkTouch" src/main/java/dev/aicompanion/mod/build/DigController.java | head -5
```

Phase 20 완료 확인: `prefersFortune`, `prefersSilkTouch` 구현 완료.

---

## [A] 위험 전진 감지 고도화: 인접 블록으로 용암 유추

파일: `src/main/java/dev/aicompanion/mod/build/DigController.java`

### 목표
채굴 전진 중 인접 블록 ID만 보고 용암/네더/낙사 위험을 유추하는 헬퍼 완성.
레드스톤 램프, 글로우스톤 등 용암 근처에서 자주 발견되는 블록을 단서로 활용.

### 구현

```java
/**
 * 인접 블록 ID로부터 전방 위험을 추론한다.
 * "none" | "lava" | "nether" | "void"를 반환.
 * 실제 용암 블록이 없어도 주변 단서 블록으로 유추한다.
 */
static String inferForwardHazard(String blockId) {
    if (blockId == null) return "none";
    String lower = blockId.toLowerCase(java.util.Locale.ROOT).replace("minecraft:", "");
    if (lower.contains("lava") || lower.contains("magma_block")) return "lava";
    // 레드스톤 램프·글로우스톤은 용암 인접 지형에서 자주 등장 → 용암 경고
    if (lower.contains("redstone_lamp") || lower.contains("glowstone")) return "lava";
    if (lower.contains("netherrack") || lower.contains("soul_sand")
            || lower.contains("soul_soil") || lower.contains("crimson")
            || lower.contains("warped")) return "nether";
    if (lower.contains("void_air") || lower.contains("cave_air")) return "none";
    return "none";
}

/**
 * 위험 유형이 즉시 전진을 중단해야 할 수준인지 판단.
 */
static boolean shouldAbortAdvance(String hazardType) {
    return "lava".equals(hazardType) || "void".equals(hazardType);
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/build/DigControllerHazardInferTest.java` (새로 생성)

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class DigControllerHazardInferTest {
    @Test
    void lavaBlockReturnsLava() {
        assertEquals("lava", DigController.inferForwardHazard("minecraft:lava"));
        assertEquals("lava", DigController.inferForwardHazard("minecraft:magma_block"));
    }

    @Test
    void redstoneLampInfersLava() {
        assertEquals("lava", DigController.inferForwardHazard("minecraft:redstone_lamp"));
    }

    @Test
    void glowstoneInfersLava() {
        assertEquals("lava", DigController.inferForwardHazard("minecraft:glowstone"));
    }

    @Test
    void netherBlocksReturnNether() {
        assertEquals("nether", DigController.inferForwardHazard("minecraft:netherrack"));
        assertEquals("nether", DigController.inferForwardHazard("minecraft:soul_sand"));
        assertEquals("nether", DigController.inferForwardHazard("minecraft:crimson_stem"));
    }

    @Test
    void unknownBlockReturnsNone() {
        assertEquals("none", DigController.inferForwardHazard("minecraft:stone"));
        assertEquals("none", DigController.inferForwardHazard(null));
    }

    @Test
    void shouldAbortForLava() {
        assertTrue(DigController.shouldAbortAdvance("lava"));
        assertFalse(DigController.shouldAbortAdvance("nether"));
        assertFalse(DigController.shouldAbortAdvance("none"));
    }
}
```

---

## [B] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX2 Phase 22 완료 업데이트.

---

## 체크리스트

- [x] [A] inferForwardHazard / shouldAbortAdvance + DigControllerHazardInferTest
- [ ] [B] `./gradlew test` 전체 통과

**예상 시간**: 20-25분

## 실행 결과

- `DigController`에 `inferForwardHazard(String)` / `shouldAbortAdvance(String)`를 추가해 인접 블록 ID만으로 `lava` / `nether` / `void` / `none` 위험을 분류하는 helper를 만들었다.
- 기존 `classifyForwardHazardBlockIds(...)`는 위 helper를 먼저 사용하도록 정리해서, 새 hazard inference가 테스트용 helper에만 머물지 않고 현재 전진 중단 판단과 같은 축을 공유하게 맞췄다.
- `DigControllerHazardInferTest`를 추가해 lava/magma, redstone lamp, glowstone, nether blocks, unknown blocks, abort rule(`lava`/`void`만 중단)을 검증하도록 했다.
- 검증:
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.DigControllerHazardInferTest" --no-parallel --no-daemon`
  - 시도: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`
  - 결과: 두 명령 모두 sandbox가 single-use Gradle daemon bootstrap socket 생성을 막아 시작 단계에서 실패 (`java.net.SocketException: Operation not permitted`)
