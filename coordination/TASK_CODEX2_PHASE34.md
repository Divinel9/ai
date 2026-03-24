# CODEX2 Phase 34 작업 지시서 (60-90분)

**담당 도메인**: 수집 (GatherController) + 메모리 (MemorySystem)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙

- 컨트롤러에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "pickedUpEntityIds\|pickupUUID\|gather:complete\|gather:picked" \
  src/main/java/dev/aicompanion/mod/gather/GatherController.java | head -20

grep -n "MAX_MEMORIES\|prune\|evict\|OBSERVATION" \
  src/main/java/dev/aicompanion/mod/memory/MemorySystem.java | head -20
```

Phase 26 완료 확인: `pickedUpEntityIds` (UUID 캐시) 존재.

---

## 배경

현재 `GatherController`는 아이템을 주울 때 단순 OBSERVATION 이벤트만 기록한다.
수집 결과가 구조화되지 않아 AgentContextBuilder나 다른 컴포넌트가 "무엇을 얼마나 주웠는지" 파악할 수 없다.
또한 `MemorySystem`의 `MAX_MEMORIES = 256`이 전체 이벤트에 적용되는데,
OBSERVATION 타입 이벤트가 폭발적으로 쌓이면 중요한 ACTION_OUTCOME/EVALUATION 이벤트가 밀려난다.
Phase 34에서는 수집 이벤트 구조화와 타입별 이벤트 한도를 구현한다.

---

## 작업 목표 (구현 방법은 직접 설계할 것)

### 1. GatherController 수집 완료 이벤트 구조화

`GatherController.java`에서 아이템 픽업 완료 시점을 찾아 다음을 구현하라:

- `setLastWorkCycleSummary` 포맷을 `"gather:complete:item=<itemId>:count=<n>"` 으로 표준화한다.
  - `<itemId>`는 Minecraft item registry path (예: `wheat`, `iron_ore`, `coal`).
  - `<n>`은 이번 틱에 주운 아이템 수량.
- `MemorySystem.record()`를 호출할 때 summary를 동일 포맷으로 기록한다:
  - `"Gathered item=" + itemId + " count=" + count`
  - `MemoryEventType.OBSERVATION`, importance=2.
- UUID 캐시(`pickedUpEntityIds`)가 꽉 차면 가장 오래된 항목을 먼저 제거한다 (현재 `LinkedHashSet` 기반이면 이미 순서 보장 — 확인 후 적용).

### 2. MemorySystem 타입별 이벤트 한도 구현

`MemorySystem.java`에 다음을 추가하라:

- `private static final int MAX_OBSERVATION_EVENTS = 100;` 상수 추가.
- `record()` 메서드 내부에서 이벤트 추가 직후, `MemoryEventType.OBSERVATION` 타입 이벤트 개수가 `MAX_OBSERVATION_EVENTS`를 초과하면 **importance가 가장 낮고 gameTime이 가장 오래된** OBSERVATION 이벤트를 제거한다.
- 기존 `prune()` (MAX_MEMORIES=256 전체 cap)은 그대로 유지한다. 타입별 한도는 추가 레이어다.
- 새 private 메서드 `pruneObservationEvents()`를 추가해 위 로직을 캡슐화하라.

### 3. MemorySystem에 타입별 카운트 조회 메서드 추가

```java
public int countEventsByType(MemoryEventType type)
```
- 현재 저장된 이벤트 중 해당 타입의 개수를 반환한다.
- 테스트에서 한도 적용 검증에 사용.

### 4. 기존 동작 하위 호환성 유지

- 기존 `summarizeRecentTradeObservations`, `summarizeGatherResourceTrend` 등 모든 요약 메서드 정상 동작.
- 기존 `GatherControllerTest`, `GatherResourceTrendTest` 등 기존 테스트 회귀 없음.

---

## 구현 범위 (반드시 읽고 수정해야 할 파일들)

다음 파일들을 전체 읽고 아이템 픽업 완료 분기와 기존 이벤트 기록 패턴을 파악하라:

1. `gather/GatherController.java` — 픽업 완료 분기 및 setLastWorkCycleSummary 위치
2. `memory/MemorySystem.java` — prune() 구조, record() 흐름, MAX_MEMORIES 상수
3. `memory/MemoryEvent.java` — 필드 구조 (type, importance, gameTime)
4. `memory/MemoryEventType.java` — 타입 열거값 확인

수정 허용 파일: `gather/GatherController.java`, `memory/MemorySystem.java`

---

## 테스트

파일: `src/test/java/dev/aicompanion/mod/memory/GatherEventStructureTest.java` (새로 생성)

최소 12개의 테스트를 작성하라. 다음 케이스를 반드시 포함해야 한다:

```java
package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class GatherEventStructureTest {

    // 1. OBSERVATION 이벤트 101개 추가 시 → countEventsByType(OBSERVATION) == 100
    @Test void observationEventsCapAtHundred() { ... }

    // 2. OBSERVATION 100개 + ACTION_OUTCOME 10개 → ACTION_OUTCOME 10개 유지
    @Test void observationCapDoesNotEvictOtherTypes() { ... }

    // 3. importance=1 이벤트가 importance=5보다 먼저 제거
    @Test void lowestImportanceEvictedFirst() { ... }

    // 4. importance 동일 시 오래된 이벤트가 먼저 제거
    @Test void oldestEvictedWhenSameImportance() { ... }

    // 5. OBSERVATION 99개 → 100번째 추가 후 카운트 100 (경계값)
    @Test void ninetyNineObservationsAllowOneMore() { ... }

    // 6. OBSERVATION 0개 → countEventsByType(OBSERVATION) == 0
    @Test void emptyMemoryReturnsZeroCount() { ... }

    // 7. prune()이 여전히 동작: 전체 이벤트 257개 → 256개
    @Test void globalPruneStillWorks() { ... }

    // 8. gather:complete:item=wheat:count=5 형태의 summary 파싱 검증
    @Test void gatherCompleteSummaryFormat() {
        String summary = "gather:complete:item=wheat:count=5";
        assertTrue(summary.startsWith("gather:complete:item="));
        assertTrue(summary.contains(":count="));
    }

    // 9. countEventsByType(ACTION_OUTCOME) 정확히 반환
    @Test void countActionOutcomeEvents() { ... }

    // 10. record() 후 pruneObservationEvents 자동 실행 확인
    @Test void pruneTriggeredAutomaticallyOnRecord() { ... }

    // 11. OBSERVATION 한도 이후 추가한 이벤트가 실제로 저장됨 (최신 이벤트 유지)
    @Test void newestObservationKeptAfterEviction() { ... }

    // 12. snapshot() 이후 수정해도 내부 상태에 영향 없음 (불변 복사본)
    @Test void snapshotIsImmutable() { ... }
}
```

---

## 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

기존 Gather/Memory 테스트 회귀 없음 + `GatherEventStructureTest` 12개 통과.
`coordination/STATE.md` CODEX2 Phase 34 완료 업데이트.

---

## 체크리스트

- [x] `GatherController.java` 전체 읽기 (픽업 완료 분기 파악)
- [x] `MemorySystem.java` 전체 읽기 (prune 구조 파악)
- [x] `MemoryEvent.java`, `MemoryEventType.java` 읽기
- [x] GatherController 픽업 완료 시 `"gather:complete:item=X:count=N"` 형태로 summary 표준화
- [x] `MemorySystem.MAX_OBSERVATION_EVENTS = 100` 추가
- [x] `pruneObservationEvents()` 구현 (importance 낮은 것 → 오래된 것 순서로 제거)
- [x] `record()` 내부에서 `pruneObservationEvents()` 자동 호출
- [x] `countEventsByType(MemoryEventType)` 추가
- [x] `GatherEventStructureTest` 12개 작성
- [ ] 기존 Gather/Memory 테스트 회귀 없음
- [ ] 전체 빌드 통과

**예상 시간**: 60-90분
