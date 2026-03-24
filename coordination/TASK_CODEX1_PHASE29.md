# CODEX1 Phase 29 작업 지시서 (60-90분)

**담당 도메인**: 전투 (CombatController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙

- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "CombatMode\|combatMode\|LOW_HP\|MID_HP\|HIGH_HP\|currentSessionEnemyLog" \
  src/main/java/dev/aicompanion/mod/combat/CombatController.java | head -10
```

Phase 25 완료 확인: `currentSessionEnemyLog`, `extractMostFrequentEnemyFromMemory` 존재.

---

## 작업 목표 (구현 방법은 직접 설계할 것)

현재 CombatController는 체력과 무관하게 동일한 전투 방식을 사용한다.
체력 구간에 따라 전투 모드를 자동 전환해 실전에서 생존율을 높여야 한다.

### 요구사항

**1. CombatMode enum 설계 및 추가**

`CombatController.java` 내부에 다음 동작 특성을 가진 enum을 정의하라:

| 모드 | 체력 조건 | 전투 특성 |
|------|---------|---------|
| `AGGRESSIVE` | 체력 > 60% | 빠른 접근, 근접 공격 우선, 킷팅 비활성화 |
| `BALANCED` | 30% < 체력 ≤ 60% | 기존 동작 유지 (접근 + 킷팅 혼합) |
| `DEFENSIVE` | 체력 ≤ 30% | 킷팅 우선, 근접 공격 최소화, 원거리 적 회피 강화 |

**2. 체력 기반 모드 자동 전환**

- `tick()` 내부에서 매 틱 현재 체력%를 계산해 `CombatMode`를 결정한다.
- 모드가 바뀔 때만 `companion.getBehaviorSettings().setLastWorkCycleSummary("combat:mode:" + newMode.name().toLowerCase())` 를 호출한다 (매 틱 호출 금지).
- 모드 전환 로직은 기존 `shouldAutoRetreat()` 이전에 실행해야 한다.

**3. 모드별 전투 동작 분기**

- `attemptKitingApproach()` 또는 킷팅 관련 로직: `AGGRESSIVE` 모드에서는 킷팅을 시도하지 않고 바로 접근한다.
- `selectTarget()` 또는 위협 점수 계산: `DEFENSIVE` 모드에서는 원거리 적(Skeleton 등)의 점수를 +40 더 올린다 (거리를 우선 벌려야 하므로).
- `AGGRESSIVE` 모드에서는 `ATTACK_REACH` 범위에 들어오면 쿨다운 없이 즉시 공격 시도.

**4. 기존 동작 호환성 유지**

- 기존 테스트(`CombatControllerThreatScoreTest`, `CombatMemoryLearningTest`, `CombatMemoryIntegrationTest`, `CombatControllerStateResetTest`)가 모두 통과해야 한다.
- 기존 `AUTO_RETREAT_HEALTH_RATIO = 0.30F` 기준 자동 후퇴는 그대로 유지한다 (DEFENSIVE 모드와 독립).

---

## 구현 범위 (반드시 수정해야 할 메서드들)

다음 메서드들을 모두 읽고 CombatMode가 각각에 어떻게 영향을 미치는지 직접 설계하라:

1. `tick()` — 모드 계산 및 상태 전환
2. `selectTarget()` 또는 위협 점수 반영 로직 — DEFENSIVE 시 원거리 적 +40
3. `attemptKitingApproach()` 또는 킷팅 진입 조건 — AGGRESSIVE 시 킷팅 불필요
4. `shouldAutoRetreat()` — DEFENSIVE 모드에서 후퇴 트리거를 40% 이상으로 상향
5. 모드 전환 알림 (`setLastWorkCycleSummary`) — 모드 바뀔 때만 1회

---

## 테스트

파일: `src/test/java/dev/aicompanion/mod/combat/CombatModeTest.java` (새로 생성)

최소 12개의 테스트를 작성하라. 다음 케이스를 반드시 포함해야 한다:

```java
package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CombatModeTest {

    // 1. 체력 70% → AGGRESSIVE
    @Test void highHealthIsAggressive() { ... }

    // 2. 체력 50% → BALANCED
    @Test void midHealthIsBalanced() { ... }

    // 3. 체력 25% → DEFENSIVE
    @Test void lowHealthIsDefensive() { ... }

    // 4. 체력 정확히 60% 경계 → BALANCED (60%는 BALANCED)
    @Test void exactlyAtAggressiveThresholdIsBalanced() { ... }

    // 5. 체력 정확히 30% 경계 → DEFENSIVE (30%는 DEFENSIVE)
    @Test void exactlyAtDefensiveThreshold() { ... }

    // 6. 체력 100% (풀 체력) → AGGRESSIVE
    @Test void fullHealthIsAggressive() { ... }

    // 7. 체력 1% → DEFENSIVE
    @Test void criticalHealthIsDefensive() { ... }

    // 8. DEFENSIVE 모드에서 원거리 적 점수가 높아야 함
    @Test void defensiveModeBoostsRangedEnemyScore() { ... }

    // 9. AGGRESSIVE 모드에서 원거리 적 점수 추가 없음
    @Test void aggressiveModeNoRangedBoost() { ... }

    // 10. 모드 전환 감지: 70% → 25% 이동 시 AGGRESSIVE → DEFENSIVE
    @Test void modeTransitionDetected() { ... }

    // 11. 같은 모드 유지 시 전환 발생하지 않음
    @Test void noTransitionWhenModeUnchanged() { ... }

    // 12. computeMostFrequentEnemy가 여전히 동작 (기존 Phase 21 계약 유지)
    @Test void computeMostFrequentEnemyStillWorks() {
        assertEquals("zombie", CombatController.computeMostFrequentEnemy(
            java.util.List.of("zombie", "zombie", "creeper")));
    }
}
```

각 테스트 내용은 CombatMode enum의 실제 시그니처에 맞게 직접 구현하라.

---

## 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

기존 테스트 4개 + 새 테스트 12개 = 총 16개 이상 통과.
`coordination/STATE.md` CODEX1 Phase 29 완료 업데이트.

---

## 체크리스트

- [x] CombatController.java 전체 읽고 tick() 흐름 파악
- [x] `CombatMode` enum 정의 (AGGRESSIVE / BALANCED / DEFENSIVE)
- [x] `resolveCurrentCombatMode(float healthRatio)` static 메서드 추가
- [x] `tick()` 에서 매 틱 모드 계산, 변경 시에만 summary 기록
- [x] `selectTarget()` / 위협 점수에 DEFENSIVE 시 원거리 +40 반영
- [x] `attemptKitingApproach()` AGGRESSIVE 시 킷팅 스킵
- [x] `shouldAutoRetreat()` DEFENSIVE 시 임계값 40%로 상향
- [x] `CombatModeTest` 12개 테스트 전부 통과
- [x] 기존 전투 테스트 4개 회귀 없음
- [x] 전체 빌드 통과

**예상 시간**: 60-90분
