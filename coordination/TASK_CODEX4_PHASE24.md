# CODEX4 Phase 24 작업 지시서 (25-35분)

**담당 도메인**: 거래 (TradeTaskController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙 (반드시 준수)

- **RegistryLexicon**에 한국어 구문 목록 추가 금지. 동의어→ID 매핑(`resolveEntity` 등)만 허용.
- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용 (`trade:seek_other_villager` 등).
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "isBreedCooldownExpired\|computeBreedCooldownRemaining" src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java | head -5
```

Phase 20 완료 확인: `isBreedCooldownExpired`, `computeBreedCooldownRemaining` 구현 완료.

---

## [A] 거래 실패 전략 전환: 3회 실패 → 다른 주민 탐색

파일: `src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java`

### 목표
같은 주민과의 연속 거래 실패 횟수를 기반으로 다른 주민을 탐색해야 할 시점인지 판별.
3회 이상 연속 실패 시 `trade:seek_other_villager` 상태를 반환.

### 구현

```java
private static final int TRADE_FAIL_THRESHOLD = 3;

/**
 * 연속 거래 실패 횟수가 임계값(3회)에 도달했으면 true.
 */
static boolean shouldSeekOtherVillager(int consecutiveFailures) {
    return consecutiveFailures >= TRADE_FAIL_THRESHOLD;
}

/**
 * 거래 실패 횟수에 따른 상태 코드 반환.
 * - 임계값 미만: "trade:retry:N"
 * - 임계값 이상: "trade:seek_other_villager"
 */
static String tradeFailureStatus(int consecutiveFailures) {
    if (consecutiveFailures >= TRADE_FAIL_THRESHOLD) {
        return "trade:seek_other_villager";
    }
    return "trade:retry:" + consecutiveFailures;
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/TradeFailureStrategyTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class TradeFailureStrategyTest {
    @Test
    void noSwitchBelowThreshold() {
        assertFalse(TradeTaskController.shouldSeekOtherVillager(0));
        assertFalse(TradeTaskController.shouldSeekOtherVillager(2));
    }

    @Test
    void switchAtThreshold() {
        assertTrue(TradeTaskController.shouldSeekOtherVillager(3));
        assertTrue(TradeTaskController.shouldSeekOtherVillager(5));
    }

    @Test
    void retryStatusBelowThreshold() {
        assertEquals("trade:retry:0", TradeTaskController.tradeFailureStatus(0));
        assertEquals("trade:retry:2", TradeTaskController.tradeFailureStatus(2));
    }

    @Test
    void seekOtherVillagerStatusAtThreshold() {
        assertEquals("trade:seek_other_villager", TradeTaskController.tradeFailureStatus(3));
        assertEquals("trade:seek_other_villager", TradeTaskController.tradeFailureStatus(10));
    }
}
```

---

## [B] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX4 Phase 24 완료 업데이트.

---

## 체크리스트

- [x] [A] shouldSeekOtherVillager / tradeFailureStatus + TradeFailureStrategyTest
- [ ] [B] `./gradlew test` 전체 통과

**예상 시간**: 20-25분
