# CODEX3 Phase 35 작업 지시서 (60-90분)

**담당 도메인**: 건설 (BuildController) / 관찰 (ObservationReportHandler) / 태스크큐 (CompanionTaskQueue) / 컨텍스트 (ContextResolver)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙

- 컨트롤러에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "completionChains\|registerChain\|enqueueRegisteredFollowUp\|lastTerminalTask" \
  src/main/java/dev/aicompanion/mod/task/CompanionTaskQueue.java

grep -n "밭\|농장\|farm\|resolveRememberedReference\|findPointsOfInterest" \
  src/main/java/dev/aicompanion/mod/dialogue/ContextResolver.java
```

Phase 31 완료 확인: `lastTerminalTask()`, `completionChains` 존재.

---

## 배경

현재 `CompanionTaskQueue.registerChain(actionId, followUp)` 은 완료(COMPLETED) 시에만 체인 태스크를 실행한다.
실패(FAILED) 했을 때는 아무것도 하지 않는다.
또한 `ContextResolver.resolveRememberedReference()` 는 "집", "채굴", "건축" 키워드를 지원하지만
"밭" / "농장" 키워드로 농장 POI를 찾는 기능이 없다.
Phase 35에서는 이 두 가지 빠진 연결을 구현한다.

---

## 작업 목표 (구현 방법은 직접 설계할 것)

### 1. CompanionTaskQueue 조건부 체인 (fail-path 지원)

`CompanionTaskQueue.java`에 다음을 구현하라:

**새 메서드** `registerConditionalChain(String actionId, CompanionTask onComplete, CompanionTask onFail)`:
- 동일 `actionId`에 대해 완료(COMPLETED) 시 → `onComplete` 실행, 실패(FAILED) 시 → `onFail` 실행.
- 어느 쪽이든 null이면 해당 경로는 무시한다.
- 기존 `registerChain(actionId, followUpTask)` 는 `registerConditionalChain(actionId, followUpTask, null)` 과 동일하게 동작해야 한다 (하위 호환).

**내부 자료구조 변경**:
- 현재 `Map<String, CompanionTask> completionChains`를 `Map<String, ConditionalChain>` (또는 내부 record) 으로 교체하라.
- `ConditionalChain`은 `onComplete`, `onFail` 두 필드를 가진다 (어느 쪽이든 null 허용).
- `enqueueRegisteredFollowUp()` 에서 태스크 상태(COMPLETED/FAILED)를 보고 적절한 체인을 선택한다.

**NBT 직렬화**:
- `completionChains`는 현재 NBT에 저장되지 않는다 (세션 휘발성). 이 동작을 유지하라.

### 2. ContextResolver 농장 POI 참조 해결

`ContextResolver.java`의 `resolveRememberedReference()` 메서드를 수정하라:

- 텍스트에 `"밭"` 또는 `"농장"` 이 포함된 경우:
  - `companion.getMemorySystem().findPointsOfInterest("farm")` 을 호출해 가장 최근에 본 farm POI 위치를 반환한다.
  - POI가 없으면 `null` 반환 (fallback 없음).
- `resolveRememberedReference(String text, BlockPos, BlockPos)` 오버로드 (3인자)와 `resolveRememberedReference(String text, BlockPos, BlockPos, BlockPos)` 오버로드 (4인자) 모두 동일하게 처리해야 한다.

**주의**: `resolveRememberedReference`의 static 버전(테스트용)은 `CompanionEntity` 없이 호출되므로 farm 해결은 `companion`을 받는 `resolveLocation(String, CompanionEntity)` 내부 경로에서만 동작해야 한다. static 버전에는 영향 없음.

### 3. ContextResolver farm POI — 가장 최근 sightings 우선 정렬

`findPointsOfInterest("farm")` 결과가 여러 개일 경우:
- `lastSeenGameTime` 내림차순으로 정렬 후 첫 번째를 사용한다.
- MemorySystem의 `findPointsOfInterest(kind)` 는 이미 `lastSeenGameTime` 내림차순 정렬을 지원한다 — 이를 활용하라.

---

## 구현 범위 (반드시 읽고 수정해야 할 파일들)

1. `task/CompanionTaskQueue.java` — 전체 읽기: completionChains 구조, enqueueRegisteredFollowUp, NBT I/O
2. `task/CompanionTask.java` — status(), isTerminal(), COMPLETED/FAILED 판별 방법
3. `dialogue/ContextResolver.java` — 전체 읽기: resolveRememberedReference 모든 오버로드
4. `memory/MemorySystem.java` — findPointsOfInterest(kind) 시그니처 및 정렬 방식 확인

수정 허용 파일: `task/CompanionTaskQueue.java`, `dialogue/ContextResolver.java`

---

## 테스트

파일: `src/test/java/dev/aicompanion/mod/task/ConditionalChainAndFarmResolverTest.java` (새로 생성)

최소 12개의 테스트를 작성하라. 다음 케이스를 반드시 포함해야 한다:

```java
package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class ConditionalChainAndFarmResolverTest {

    // --- CompanionTaskQueue 조건부 체인 ---

    // 1. COMPLETED 태스크 → onComplete 태스크가 큐에 추가됨
    @Test void completedTaskEnqueuesOnCompleteChain() { ... }

    // 2. FAILED 태스크 → onFail 태스크가 큐에 추가됨
    @Test void failedTaskEnqueuesOnFailChain() { ... }

    // 3. onFail=null 이면 실패 후 아무것도 추가되지 않음
    @Test void nullOnFailIsIgnored() { ... }

    // 4. onComplete=null 이면 완료 후 아무것도 추가되지 않음
    @Test void nullOnCompleteIsIgnored() { ... }

    // 5. 기존 registerChain(actionId, followUp) 완료 체인 여전히 동작
    @Test void legacyRegisterChainStillWorks() { ... }

    // 6. 다른 actionId 완료 → 해당 actionId의 체인 발동 안 됨
    @Test void chainOnlyTriggeredForMatchingActionId() { ... }

    // 7. 조건부 체인 등록 후 큐 clear → 체인 등록 초기화 (completionChains는 non-persistent)
    @Test void chainsResetAfterReplaceWith() { ... }

    // --- ContextResolver 농장 POI 해결 ---

    // 8. "밭" 포함 텍스트 → farm POI 위치 반환
    @Test void farmKeywordResolvesToFarmPoi() { ... }

    // 9. "농장" 포함 텍스트 → farm POI 위치 반환
    @Test void farmKoreanKeywordResolvesToFarmPoi() { ... }

    // 10. farm POI 없으면 null 반환
    @Test void missingFarmPoiReturnsNull() { ... }

    // 11. farm POI 여러 개 → lastSeenGameTime 가장 큰 것 반환
    @Test void mostRecentFarmPoiSelected() { ... }

    // 12. "집" 텍스트 → 기존 home 해결 여전히 동작 (회귀 없음)
    @Test void homeKeywordStillWorks() { ... }
}
```

---

## 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-HOME ./gradlew test --no-parallel --no-daemon
```

기존 CompanionTask*, Build*, Observation*, ContextResolver* 테스트 회귀 없음 + 새 테스트 12개 통과.
`coordination/STATE.md` CODEX3 Phase 35 완료 업데이트.

---

## 체크리스트

- [x] `CompanionTaskQueue.java` 전체 읽기 (completionChains 구조 파악)
- [x] `CompanionTask.java` status()/isTerminal() 확인
- [x] `ConditionalChain` 내부 record 또는 클래스 설계
- [x] `completionChains` 자료구조를 `Map<String, ConditionalChain>` 으로 교체
- [x] `registerConditionalChain(actionId, onComplete, onFail)` 구현
- [x] `registerChain()` 이 `registerConditionalChain(id, task, null)` 과 동일 동작 유지
- [x] `enqueueRegisteredFollowUp()` 에서 FAILED 경로 처리 추가
- [x] `ContextResolver.java` 전체 읽기 (resolveRememberedReference 오버로드 파악)
- [x] `resolveRememberedReference` 에서 "밭"/"농장" → farm POI 해결 추가
- [ ] `ConditionalChainAndFarmResolverTest` 12개 테스트 전부 통과
- [ ] 기존 태스크/컨텍스트 테스트 회귀 없음
- [ ] 전체 빌드 통과

**예상 시간**: 60-90분
