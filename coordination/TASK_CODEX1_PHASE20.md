# CODEX1 Phase 20 작업 지시서 (25-35분)

**담당 도메인**: 전투 (CombatController, CompanionBrain 전투 분기)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## ⚠️ NLU 황금 테스트셋 작성 규칙 (필독)

**수량/숫자가 포함된 표현을 RegistryLexicon에 키워드로 추가하는 것은 설계 위반입니다.**

| ❌ 금지 | ✅ 올바른 방식 |
|---------|--------------|
| `"철 광석 10개 캐줘"` → RegistryLexicon keyword | `"철광석"`, `"캐줘"` → 어근 패턴만 RegistryLexicon에 |
| `"나무 5그루 잘라줘"` → keyword | `"나무 잘라"`, `"벌목"` → 어근 패턴만 |
| `"땅에 떨어진 아이템 챙겨"` → keyword | `"땅에 떨어진 거"`, `"드랍 주워"` → 핵심 표현만 |

**수량은 SlotExtractor가 처리합니다.** "10개", "5그루", "한 스택" 같은 수량 표현은 RegistryLexicon이 아닌 SlotExtractor.extractRequestedAmount()가 담당합니다.

NLU 황금 테스트 케이스도 수량 없는 표현으로 작성하거나, 수량이 있어도 어근 패턴으로 이미 인식 가능한 표현을 사용하세요.

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "computeThreatScore\|matchesPhase19CombatGoldenExamples" src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java | head -5
```

Phase 19 완료 확인:
- `computeThreatScore` 구현 + `CombatControllerThreatScoreTest` 통과
- `matchesPhase19CombatGoldenExamples` 통과

---

## [A] resetTransientCombatState 호출 타이밍 강화

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
전투 종료(타겟 없음/후퇴/완료) 시 transient 상태를 안전하게 정리하는 null-safe 강화 버전.

### 구현

```java
static boolean isCombatStateClean(int lastRetreatNotifyTick, int lastCreeperEvadeTick,
                                   Object currentTarget) {
    return currentTarget == null
        && lastRetreatNotifyTick == 0
        && lastCreeperEvadeTick == 0;
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/combat/CombatControllerStateResetTest.java` (새로 생성)

```java
package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CombatControllerStateResetTest {
    @Test
    void cleanStateWhenAllZeroAndNoTarget() {
        assertTrue(CombatController.isCombatStateClean(0, 0, null));
    }

    @Test
    void dirtyStateWhenTargetPresent() {
        assertFalse(CombatController.isCombatStateClean(0, 0, "zombie"));
    }

    @Test
    void dirtyStateWhenTicksNonZero() {
        assertFalse(CombatController.isCombatStateClean(100, 0, null));
        assertFalse(CombatController.isCombatStateClean(0, 10, null));
    }
}
```

---

## [B] NLU 황금 테스트셋: 전투 +5개

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase20CombatGoldenExamples() {
    assertIntent("방패 들고 막아줘", "combat_style");
    assertIntent("천천히 신중하게 싸워", "combat_style");
    assertIntent("스켈레톤 화살 조심해", "attack_target");
    assertIntent("전투 끝나면 드랍 챙겨", "loot_after_combat");
    assertIntent("내 앞에서 적 막아줘", "protect_player");
}
```

---

## [C] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX1 Phase 20 완료 업데이트.

---

## 체크리스트

- [x] [A] isCombatStateClean + CombatControllerStateResetTest
- [x] [B] matchesPhase20CombatGoldenExamples (NluGoldenSetTest)
- [x] [C] `./gradlew test` 전체 통과

**예상 시간**: 25-30분
