# CODEX4 Phase 36 작업 지시서 (60-90분)

**담당 도메인**: 농사/동물/거래/유틸리티 (FarmingTaskController, AnimalTaskController, UtilityTaskController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙

- 컨트롤러에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "tickSleep\|tickSleepInBed\|use_bed\|sleep_in_bed\|BedBlock\|bed" \
  src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java | head -20

grep -n "ANIMAL_OVERCROWDING_THRESHOLD\|computeOptimal\|isOvercrowded\|breed" \
  src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java | head -15

grep -n "TICKS_PER_CROP_STAGE\|tickIdleAutonomy\|idleSuggest\|maturing\|emerald" \
  src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java | head -15
```

Phase 32 완료 확인: `isReadyForEmeraldCycle()`, `emeraldCycleReadyStatus()`, `tickIdleAutonomy()` 존재.

---

## 배경

이번 Phase는 세 가지 독립적인 개선을 한 번에 처리한다.

1. **UtilityTaskController `tickSleep()`**: 침대 사용 시 가장 가까운 침대를 찾아 이동 → 수면 → 결과 기록하는 완전한 상태 머신이 필요하다. 현재 구현 상태를 직접 읽고 부족한 부분을 파악한 후 완성하라.

2. **AnimalTaskController 번식 최적화**: `isOvercrowded()` 는 단순 임계값 비교만 한다. 최적 번식 수량을 계산하는 로직이 없어서 "몇 마리를 더 번식시켜야 하는가"를 외부에서 알 수 없다.

3. **FarmingTaskController 성숙 예측 idle 신호**: `tickIdleAutonomy()` 가 에메랄드 사이클 준비 신호를 보내지만, 작물이 아직 성숙하지 않았을 때 "언제쯤 수확 가능한지" 예측 정보를 제공하지 않는다.

---

## 작업 목표 (구현 방법은 직접 설계할 것)

### 1. UtilityTaskController `tickSleep()` 완성

`UtilityTaskController.java`의 `tickSleep()` 를 전체 읽고 다음을 확인/구현하라:

- 주변 침대 탐색: `companion.getWorld()` 에서 반경 16블록 내 `BedBlock` 블록 탐색. 없으면 `"utility:failed:no-bed"` 상태 코드로 실패 후 clear.
- 이동: 침대까지 이동 (`squaredDistanceTo < 4.0`이 될 때까지).
- 수면 시도: `BedBlock.isBed(state)` 확인 후 `companion.sleep(bedPos)` 호출 (없으면 직접 sleep 호출 방식 조사).
- 검증: 수면 성공 여부 판단 — `companion.isSleeping()` 이 true 이면 성공.
- 성공: `"utility:sleeping:bed"` 상태 코드, MemorySystem에 POI kind="shelter", `recordActionOutcome("utility_sleep", true, ...)` 기록.
- 실패: `"utility:failed:sleep-rejected"` 상태 코드.
- 기존 `tickSleep` 코드가 이미 위 흐름을 완전히 구현했다면, **그것을 확인하고 누락된 MemorySystem 기록만 추가**하라.

### 2. AnimalTaskController 최적 번식 수량 계산

`AnimalTaskController.java`에 다음 static 메서드를 추가하라:

```
computeOptimalBreedCount(int currentCount, int targetCount, int maxCount)
```

계약:
- `targetCount` 마리가 되도록 번식 횟수를 반환한다.
- 번식 1회 = 새 개체 1마리 증가.
- `currentCount + result <= maxCount` 를 보장한다 (`maxCount`는 과밀 기준 = `ANIMAL_OVERCROWDING_THRESHOLD`).
- `currentCount >= targetCount` 이면 0 반환.
- `currentCount >= maxCount` 이면 0 반환.
- `result = min(targetCount - currentCount, maxCount - currentCount)`.
- 음수 입력은 0으로 처리한다.

추가로, `tickBreedAnimals()` 내부에서 번식 성공 시 `"animal:bred:X:count=N"` 형태로 상태 코드를 기록하라:
- 기존 `"animal:bred:X"` 포맷을 `"animal:bred:X:count=1"` 으로 변경한다 (번식 1회 = 항상 1마리).

### 3. FarmingTaskController 성숙 예측 idle 신호

`FarmingTaskController.java`의 `tickIdleAutonomy()` 를 수정하라:

현재 흐름: 에메랄드 사이클 준비 → `isReadyForEmeraldCycle` 확인 → 없으면 `idleAutonomySuggestion` 호출.

추가할 흐름: 에메랄드 사이클 준비도 아니고, 일반 idle 제안도 없을 때:
- 주변에 아직 익지 않은 작물 (`!CropBlock.isMature`)이 있는지 확인.
- 있으면 `"farm:maturing:crop=<cropId>:est_ticks=<estimatedTicks>"` 형태의 상태 코드를 `setLastWorkCycleSummary`로 기록 (owner에게 알림 없음 — 내부 신호).
- `<estimatedTicks>`는 `TICKS_PER_CROP_STAGE * 남은_성장_단계수` 로 계산한다.
- 이미 성숙한 작물만 있으면 이 신호를 내보내지 않는다.
- `idleSuggestCooldown` 로직과 충돌하지 않도록 별도 실행 (쿨다운 무관).

---

## 구현 범위 (반드시 읽고 수정해야 할 파일들)

다음 파일들을 전체 읽고 기존 구현 상태를 파악한 후 구현하라:

1. `gather/UtilityTaskController.java` — `tickSleep()` 구현 상태 파악
2. `gather/AnimalTaskController.java` — `isOvercrowded()`, `tickBreedAnimals()` 전체 흐름
3. `gather/FarmingTaskController.java` — `tickIdleAutonomy()`, `TICKS_PER_CROP_STAGE`, `findNearbyRipeCrop()` 구조
4. `behavior/CompanionBehaviorSettings.java` — `setLastWorkCycleSummary()` 시그니처 확인

수정 허용 파일: `gather/UtilityTaskController.java`, `gather/AnimalTaskController.java`, `gather/FarmingTaskController.java`

---

## 테스트

파일: `src/test/java/dev/aicompanion/mod/gather/PhaseThirtySixTest.java` (새로 생성)

최소 12개의 테스트를 작성하라. 다음 케이스를 반드시 포함해야 한다:

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class PhaseThirtySixTest {

    // --- AnimalTaskController.computeOptimalBreedCount ---

    // 1. currentCount=5, target=10, max=20 → 5
    @Test void breedCountReachesTarget() { ... }

    // 2. currentCount=18, target=25, max=20 → 2 (max 제한)
    @Test void breedCountRespectMaxCount() { ... }

    // 3. currentCount=10, target=10, max=20 → 0 (이미 목표 달성)
    @Test void breedCountZeroWhenAtTarget() { ... }

    // 4. currentCount=20, target=25, max=20 → 0 (이미 max)
    @Test void breedCountZeroWhenAtMax() { ... }

    // 5. currentCount=-1 (음수) → 0 (방어)
    @Test void negativeCurrentCountReturnsZero() { ... }

    // 6. target=0 → 0
    @Test void zeroTargetReturnsZero() { ... }

    // --- FarmingTaskController 성숙 예측 ---

    // 7. 성숙 예측 summary 형태 검증: "farm:maturing:crop=wheat:est_ticks=9000"
    @Test void maturingSummaryFormat() {
        String summary = "farm:maturing:crop=wheat:est_ticks=9000";
        assertTrue(summary.startsWith("farm:maturing:crop="));
        assertTrue(summary.contains(":est_ticks="));
        long estTicks = Long.parseLong(summary.split("est_ticks=")[1]);
        assertTrue(estTicks > 0);
    }

    // 8. 남은 성장 단계 3 → est_ticks = TICKS_PER_CROP_STAGE * 3
    @Test void estimatedTicksScalesWithStages() { ... }

    // 9. 성장 단계 0 (이미 성숙) → 성숙 신호 없음
    @Test void noMaturingSignalWhenAlreadyMature() { ... }

    // --- UtilityTaskController 침대 상태 코드 ---

    // 10. 침대 없음 → "utility:failed:no-bed"
    @Test void noBedResultsInFailureCode() {
        String expected = "utility:failed:no-bed";
        assertEquals("no-bed", expected.split(":")[2]);
    }

    // 11. 수면 성공 → "utility:sleeping:bed"
    @Test void sleepSuccessCode() {
        String expected = "utility:sleeping:bed";
        assertEquals("sleeping", expected.split(":")[1]);
    }

    // --- 기존 Farm/Animal 회귀 ---

    // 12. isOvercrowded(20) == true, isOvercrowded(19) == false (기존 계약 유지)
    @Test void overcrowdingThresholdUnchanged() {
        assertTrue(AnimalTaskController.isOvercrowded(20));
        assertFalse(AnimalTaskController.isOvercrowded(19));
    }
}
```

각 테스트를 실제 코드에 맞게 직접 구현하라. 테스트 10, 11은 상태 코드 문자열 형태를 검증하는 단순 테스트로 허용한다.

---

## 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

기존 Farm/Animal/Utility/EmeraldFarmingCycleTest 회귀 없음 + `PhaseThirtySixTest` 12개 통과.
`coordination/STATE.md` CODEX4 Phase 36 완료 업데이트.

---

## 체크리스트

- [x] `UtilityTaskController.java` 전체 읽기 (`tickSleep()` 현재 상태 파악)
- [x] `tickSleep()` 완전한 흐름: 탐색 → 이동 → 수면 → 검증 → 기록
- [x] `AnimalTaskController.java` 전체 읽기
- [x] `computeOptimalBreedCount(int, int, int)` static 메서드 추가
- [x] `tickBreedAnimals()` 성공 시 `"animal:bred:X:count=1"` 형태로 상태 코드 변경
- [x] `FarmingTaskController.java` 전체 읽기 (`tickIdleAutonomy()` 흐름 파악)
- [x] `tickIdleAutonomy()` 에 성숙 예측 신호 추가 (`"farm:maturing:crop=X:est_ticks=Y"`)
- [ ] `PhaseThirtySixTest` 12개 테스트 전부 통과
- [ ] 기존 Farm/Animal/Utility/EmeraldFarmingCycleTest 회귀 없음
- [ ] 전체 빌드 통과

**예상 시간**: 60-90분
