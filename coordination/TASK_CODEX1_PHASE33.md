# CODEX1 Phase 33 작업 지시서 (60-90분)

**담당 도메인**: 전투 (CombatController) + 관계 (RelationshipState)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙

- 컨트롤러에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "CombatMode\|AGGRESSIVE\|BALANCED\|DEFENSIVE\|resolveCurrentCombatMode" \
  src/main/java/dev/aicompanion/mod/combat/CombatController.java | head -10

grep -n "trust\|familiarity\|cooperation\|onCombat" \
  src/main/java/dev/aicompanion/mod/relationship/RelationshipState.java
```

Phase 29 완료 확인: `CombatMode` enum (AGGRESSIVE/BALANCED/DEFENSIVE) 존재.

---

## 배경

현재 `RelationshipState`는 명령 수락, 학습 모드, 작업 중단/재개 시에만 trust/cooperation이 변동한다.
전투 결과는 플레이어와의 신뢰에 가장 큰 영향을 주는 사건임에도 전혀 반영되지 않는다.
Phase 33의 목표는 전투 결과를 `RelationshipState`에 end-to-end로 연결하는 것이다.

---

## 작업 목표 (구현 방법은 직접 설계할 것)

### 1. RelationshipState에 전투 결과 반영 메서드 추가

`RelationshipState.java`에 다음 계약을 만족하는 메서드를 추가하라:

| 조건 | trust 변동 | cooperation 변동 | familiarity 변동 |
|------|-----------|-----------------|-----------------|
| DEFENSIVE 모드 + 생존 | +3 | 0 | +1 |
| BALANCED 모드 + 생존 | +2 | +1 | +1 |
| AGGRESSIVE 모드 + 생존 | +1 | +1 | +1 |
| 후퇴 / 사망 | -1 (min 0) | -1 (min 0) | 0 |
| 5마리 이상 처치 | 추가 cooperation +1 | — | — |
| 10마리 이상 처치 | 추가 trust +1 | — | — |

- 모든 변동은 clamp: 0..100.
- 메서드 시그니처는 직접 설계하되, 반드시 `CombatMode`(enum), `survived`(boolean), `defeatCount`(int)를 인자로 받아야 한다.
- `CombatMode` import는 `dev.aicompanion.mod.combat.CombatMode`를 사용한다.

### 2. CombatController에서 전투 종료 시 RelationshipState 호출

`CombatController.java`의 전투 완료 분기(combat complete 상태 코드 발행 직전)에서:
- `companion.getRelationshipState().onCombatComplete(currentMode, survived, totalDefeated)`를 호출한다.
- `survived`는 `shouldAutoRetreat()` 기반 자동 후퇴 발동 여부로 판단한다 (`false` = 후퇴, `true` = 정상 종료).
- `totalDefeated`는 현재 세션의 `combatDefeatedTypeCounts` 합산으로 계산한다.
- `companion.getRelationshipState()`가 없다면 `CompanionEntity`에서 이 접근자를 확인하고 적절히 연결하라.

### 3. 전투 결과를 MemorySystem에 기록

전투 종료 시 다음 형태로 메모리에 기록한다:
```
"Combat outcome: mode=X, survived=Y, defeated=Z, trust_delta=A, coop_delta=B"
```
- 실제 적용된 delta 값을 포함해야 한다.
- `MemoryEventType.ACTION_OUTCOME` 타입, importance=4 사용.

### 4. 기존 RelationshipState 메서드 하위 호환성 유지

- `onCommandAccepted()`, `onTeachModeEnabled()`, `onTaskInterrupted()`, `onTaskResumed()` 동작 그대로.
- 새 메서드 추가만; 기존 메서드 수정 금지.

---

## 구현 범위 (반드시 읽고 수정해야 할 파일들)

1. `relationship/RelationshipState.java` — 전체 읽기 후 새 메서드 추가
2. `combat/CombatController.java` — 전투 완료 분기 파악 후 호출 주입
3. `entity/CompanionEntity.java` — `getRelationshipState()` 접근자 확인
4. `memory/MemorySystem.java` — `record()` 시그니처 확인

수정 허용 파일: `combat/CombatController.java`, `relationship/RelationshipState.java`
(CompanionEntity 접근자가 없는 경우: 추가 허용, 하지만 최소 변경)

---

## 테스트

파일: `src/test/java/dev/aicompanion/mod/relationship/CombatRelationshipTest.java` (새로 생성)

최소 12개의 테스트를 작성하라. 다음 케이스를 반드시 포함해야 한다:

```java
package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.*;
import dev.aicompanion.mod.combat.CombatMode;
import org.junit.jupiter.api.Test;

final class CombatRelationshipTest {

    // 1. DEFENSIVE 모드 + 생존 → trust+3
    @Test void defensiveSurvivedBoostsTrustByThree() { ... }

    // 2. BALANCED 모드 + 생존 → trust+2, coop+1
    @Test void balancedSurvivedBoostsTrustByTwoCoopByOne() { ... }

    // 3. AGGRESSIVE 모드 + 생존 → trust+1, coop+1
    @Test void aggressiveSurvivedBoostsTrustByOneCoopByOne() { ... }

    // 4. 후퇴/사망 → trust-1, coop-1 (최소 0)
    @Test void failedCombatDecreasesTrustAndCoop() { ... }

    // 5. trust가 이미 0일 때 실패 → trust 0 유지 (underflow 없음)
    @Test void trustNeverGoesBelowZero() { ... }

    // 6. trust 100에서 성공 → trust 100 유지 (overflow 없음)
    @Test void trustNeverExceedsHundred() { ... }

    // 7. 5마리 처치 → cooperation 추가 +1
    @Test void fiveDefeatsGivesExtraCooperation() { ... }

    // 8. 10마리 처치 → trust 추가 +1
    @Test void tenDefeatsGivesExtraTrust() { ... }

    // 9. 4마리 처치 → 추가 보너스 없음
    @Test void fourDefeatsNoBonus() { ... }

    // 10. familiarity는 생존 시 항상 +1
    @Test void survivedAlwaysIncreasesFamiliarity() { ... }

    // 11. 후퇴 시 familiarity 변화 없음
    @Test void failedCombatDoesNotChangeFamiliarity() { ... }

    // 12. 기존 onCommandAccepted() 여전히 동작 (Phase 이전 계약 유지)
    @Test void onCommandAcceptedStillWorks() {
        RelationshipState state = new RelationshipState();
        int before = state.familiarity();
        state.onCommandAccepted();
        assertEquals(before + 1, state.familiarity());
    }
}
```

각 테스트 내용은 실제 시그니처에 맞게 직접 구현하라.

---

## 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

기존 전투 테스트 + 기존 관계 테스트 회귀 없음 + `CombatRelationshipTest` 12개 통과.
`coordination/STATE.md` CODEX1 Phase 33 완료 업데이트.

---

## 체크리스트

- [x] `RelationshipState.java` 전체 읽기
- [x] `CombatController.java` 전투 완료 분기 파악 (2000+ 줄, 집중해서 읽기)
- [x] `onCombatComplete(CombatMode, boolean, int)` 또는 동등한 메서드를 `RelationshipState`에 추가
- [x] 위 표의 모든 규칙 구현 (DEFENSIVE/BALANCED/AGGRESSIVE × survived/not)
- [x] 5+ / 10+ 처치 보너스 구현
- [x] `CombatController` 전투 완료 분기에서 `onCombatComplete` 호출
- [x] `MemorySystem.record()` 로 전투 결과 기록
- [x] `CombatRelationshipTest` 12개 테스트 전부 통과
- [x] 기존 전투/관계 테스트 회귀 없음
- [x] 전체 빌드 통과

**예상 시간**: 60-90분
