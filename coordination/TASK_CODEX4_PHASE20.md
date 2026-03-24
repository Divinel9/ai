# CODEX4 Phase 20 작업 지시서 (25-35분)

**담당 도메인**: 거래/동물 (TradeTaskController, AnimalTaskController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## ⚠️ NLU 황금 테스트셋 작성 규칙 (필독)

**수량/숫자가 포함된 표현을 RegistryLexicon에 키워드로 추가하는 것은 설계 위반입니다.**

| ❌ 금지 | ✅ 올바른 방식 |
|---------|--------------|
| `"밀 10개 팔아줘"` → RegistryLexicon keyword | `"팔아"`, `"밀"` → 어근 패턴만 |
| `"소 3마리 교배시켜"` → keyword | `"교배"`, `"번식"` → 어근 패턴만 |

수량("10개", "3마리")은 SlotExtractor가 처리합니다. RegistryLexicon은 의도 인식용 어근 패턴만 담습니다.

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "suggestRotationCrop\|matchesPhase19FarmGoldenExamples" src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java | head -5
```

Phase 19 완료 확인:
- `suggestRotationCrop` + `FarmingCropRotationSuggestTest` 통과
- `matchesPhase19FarmGoldenExamples` 통과

---

## [A] 동물 교배 쿨다운 검증 헬퍼

파일: `src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java`

### 목표
이전 교배 이후 6000틱(5분) 이상 지났는지 판별하는 헬퍼 추가.

### 구현

```java
private static final long BREED_COOLDOWN_TICKS = 6000L;

static boolean isBreedCooldownExpired(long lastBreedTick, long currentTick) {
    return currentTick - lastBreedTick >= BREED_COOLDOWN_TICKS;
}

static long computeBreedCooldownRemaining(long lastBreedTick, long currentTick) {
    long elapsed = currentTick - lastBreedTick;
    return Math.max(0L, BREED_COOLDOWN_TICKS - elapsed);
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/AnimalBreedCooldownTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class AnimalBreedCooldownTest {
    @Test
    void cooldownExpiredAfter6000Ticks() {
        assertTrue(AnimalTaskController.isBreedCooldownExpired(0L, 6000L));
        assertTrue(AnimalTaskController.isBreedCooldownExpired(0L, 7000L));
    }

    @Test
    void cooldownNotExpiredBefore6000Ticks() {
        assertFalse(AnimalTaskController.isBreedCooldownExpired(0L, 5999L));
        assertFalse(AnimalTaskController.isBreedCooldownExpired(1000L, 6000L));
    }

    @Test
    void remainingTicksCalculated() {
        assertEquals(1000L, AnimalTaskController.computeBreedCooldownRemaining(0L, 5000L));
        assertEquals(0L, AnimalTaskController.computeBreedCooldownRemaining(0L, 6000L));
    }
}
```

---

## [B] NLU 황금 테스트셋: 거래/동물 +5개

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase20FarmGoldenExamples() {
    assertIntent("에메랄드 농사 시작해", "farm_for_trade");
    assertIntent("주민 거래 열어줘", "open_trade");
    assertIntent("소 우유 짜줘", "milk_cow");
    assertIntent("동물 먹이 줘", "feed_animals");
    assertIntent("닭 잡아와줘", "hunt_animal");
}
```

---

## [C] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX4 Phase 20 완료 업데이트.

---

## 체크리스트

- [x] [A] isBreedCooldownExpired / computeBreedCooldownRemaining + AnimalBreedCooldownTest
- [x] [B] matchesPhase20FarmGoldenExamples (NluGoldenSetTest)
- [ ] [C] `./gradlew test` 전체 통과

**예상 시간**: 25-30분
