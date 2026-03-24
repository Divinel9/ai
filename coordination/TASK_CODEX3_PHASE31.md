# CODEX3 Phase 31 작업 지시서 (60-90분)

**담당 도메인**: 관찰 (ObservationReportHandler) + 작업 큐 (CompanionTaskQueue) + 건설 (BuildController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙

- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용.
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "categorizeEntityType\|formatEntityBreakdown\|setResultSummary\|buildResultCode\|CompanionTaskQueue" \
  src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java \
  src/main/java/dev/aicompanion/mod/build/BuildController.java \
  src/main/java/dev/aicompanion/mod/task/CompanionTaskQueue.java | head -15
```

Phase 27 완료 확인: `categorizeEntityType`, `formatEntityBreakdown`, `buildResultCode` → `setResultSummary` 연결 완료.

---

## 작업 목표

현재 작업 큐(`CompanionTaskQueue`)는 각 작업이 독립적으로 실행되고 끝난다.
건설 작업 완료 후 자동으로 수리 스캔을 시작하거나, 채굴 완료 후 관찰 보고를 자동 트리거하는
**작업 체인(task chaining)** 기능이 없다.

또한 관찰 보고의 위협 수준이 임계값을 넘으면 자동으로 경보를 발생시키는 로직도 없다.

### 요구사항

**1. CompanionTaskQueue: 완료 후 자동 체인 등록**

`CompanionTaskQueue`에 다음을 추가하라:

```java
/**
 * taskId(actionId)가 COMPLETED 상태로 전환될 때 자동으로 실행할 후속 작업을 등록.
 * 예: BUILD_STRUCTURE 완료 → REPAIR_SCAN 자동 시작
 */
void registerChain(String onCompleteActionId, CompanionTask followUpTask);

/**
 * 가장 최근에 완료된 terminal task를 반환.
 */
Optional<CompanionTask> lastTerminalTask();
```

**2. BuildController: 건설 완료 후 수리 스캔 자동 체인**

BuildController가 `BUILD_STRUCTURE` 작업을 완료할 때, 수리 스캔 CompanionTask를 자동으로 큐에 추가한다:

```java
// 건설 완료 시
String code = buildResultCode(placed, total, false);
currentTask.setResultSummary(code);
currentTask.markCompleted();

// 자동 체인: 건설 완료 후 수리 스캔
if (isBuildComplete(code)) {
    CompanionTask repairScan = new CompanionTask("REPAIR_SCAN", "건설 후 수리 필요 부위 스캔", "auto_chain", new JsonObject());
    companion.getTaskQueue().offer(repairScan);
}
```

**3. ObservationReportHandler: 위협 임계값 초과 시 자동 경보**

`tickAutonomousObservation()` 또는 관찰 보고 생성 경로에서,
hostile 엔티티 수가 5 이상이면 별도 경보 상태 코드를 반환하는 메서드를 추가하라:

```java
/**
 * hostile 수가 임계값(5) 이상이면 "observe:threat_alert:N" 반환.
 * 그 이하이면 빈 문자열 반환.
 */
static String checkThreatAlert(int hostileCount) {
    return hostileCount >= 5 ? "observe:threat_alert:" + hostileCount : "";
}
```

이 메서드를 `tickAutonomousObservation()` 내부에서 호출하고, 경보가 발생하면
일반 관찰 보고 대신 경보 코드를 우선 반환하도록 한다.

**4. 기존 호환성**

다음 기존 테스트들이 모두 통과해야 한다:
- `BuildResultIntegrationTest`, `BuildResultCodeTest`
- `EntityBreakdownTest`
- `ObservationThreatLevelTest`
- `BuildControllerObstacleTest`

---

## 구현 범위

다음 파일들을 전부 읽고 설계하라:

1. `src/main/java/dev/aicompanion/mod/task/CompanionTaskQueue.java` — **전체** (offer, poll, peek, 상태 관리 구조)
2. `src/main/java/dev/aicompanion/mod/task/CompanionTask.java` — **전체** (상태 전환 메서드 확인)
3. `src/main/java/dev/aicompanion/mod/build/BuildController.java` — **전체** (완료/abort 경로 확인)
4. `src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java` — **전체** (`tickAutonomousObservation` 흐름)

---

## 테스트

파일: `src/test/java/dev/aicompanion/mod/task/CompanionTaskChainTest.java` (새로 생성)

```java
package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

final class CompanionTaskChainTest {

    // 1. lastTerminalTask() — 빈 큐에서는 empty
    @Test void emptyQueueHasNoTerminalTask() {
        CompanionTaskQueue q = new CompanionTaskQueue();
        assertTrue(q.lastTerminalTask().isEmpty());
    }

    // 2. COMPLETED task가 큐에서 제거된 후 lastTerminalTask로 조회 가능
    @Test void completedTaskIsReturnedAsLastTerminal() {
        CompanionTaskQueue q = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "test", "user", new JsonObject());
        q.offer(task);
        task.markCompleted();
        // terminal task로 등록되어야 함
        assertTrue(q.lastTerminalTask().isPresent());
        assertEquals("BUILD_STRUCTURE", q.lastTerminalTask().get().actionId());
    }

    // 3. FAILED task도 lastTerminalTask로 조회 가능
    @Test void failedTaskIsReturnedAsLastTerminal() {
        CompanionTaskQueue q = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("DIG_TERRAIN", "test", "user", new JsonObject());
        q.offer(task);
        task.markFailed("obstacle");
        assertTrue(q.lastTerminalTask().isPresent());
        assertEquals("DIG_TERRAIN", q.lastTerminalTask().get().actionId());
    }

    // 4. 두 번째 완료 task가 첫 번째를 덮어쓴다
    @Test void latestTerminalTaskWins() {
        CompanionTaskQueue q = new CompanionTaskQueue();
        CompanionTask t1 = new CompanionTask("BUILD_STRUCTURE", "first", "user", new JsonObject());
        CompanionTask t2 = new CompanionTask("DIG_TERRAIN", "second", "user", new JsonObject());
        q.offer(t1); t1.markCompleted();
        q.offer(t2); t2.markFailed("reason");
        assertEquals("DIG_TERRAIN", q.lastTerminalTask().get().actionId());
    }

    // 5. PENDING task는 lastTerminalTask에 포함 안 됨
    @Test void pendingTaskNotTerminal() {
        CompanionTaskQueue q = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "test", "user", new JsonObject());
        q.offer(task);
        assertTrue(q.lastTerminalTask().isEmpty());
    }

    // 6. resultSummary가 설정된 terminal task
    @Test void terminalTaskPreservesResultSummary() {
        CompanionTaskQueue q = new CompanionTaskQueue();
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "test", "user", new JsonObject());
        task.setResultSummary("build:complete:15");
        q.offer(task);
        task.markCompleted();
        assertEquals("build:complete:15", q.lastTerminalTask().get().getResultSummary());
    }
}
```

파일: `src/test/java/dev/aicompanion/mod/observation/ObservationThreatAlertTest.java` (새로 생성)

```java
package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class ObservationThreatAlertTest {

    // 7. hostile 5 이상 → 경보
    @Test void fiveHostilesTriggersAlert() {
        assertEquals("observe:threat_alert:5", ObservationReportHandler.checkThreatAlert(5));
    }

    // 8. hostile 10 → 경보 (N 포함)
    @Test void tenHostilesAlertContainsCount() {
        String alert = ObservationReportHandler.checkThreatAlert(10);
        assertTrue(alert.contains("10"));
    }

    // 9. hostile 4 → 경보 없음
    @Test void fourHostilesNoAlert() {
        assertEquals("", ObservationReportHandler.checkThreatAlert(4));
    }

    // 10. hostile 0 → 경보 없음
    @Test void zeroHostilesNoAlert() {
        assertEquals("", ObservationReportHandler.checkThreatAlert(0));
    }

    // 11. hostile -1 → 경보 없음 (방어 코드)
    @Test void negativeHostilesNoAlert() {
        assertEquals("", ObservationReportHandler.checkThreatAlert(-1));
    }

    // 12. 경보 코드 형식 검증
    @Test void alertCodeFormat() {
        String alert = ObservationReportHandler.checkThreatAlert(7);
        assertTrue(alert.startsWith("observe:threat_alert:"));
        assertFalse(alert.isEmpty());
    }
}
```

---

## 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

기존 테스트 전부 + 새 테스트 12개 통과.
`coordination/STATE.md` CODEX3 Phase 31 완료 업데이트.

---

## 체크리스트

- [x] CompanionTaskQueue.java 전체 읽기
- [x] `CompanionTaskQueue.lastTerminalTask()` 추가 (terminal task 보존 로직)
- [x] `BuildController` 완료 시 REPAIR_SCAN 자동 체인 offer
- [x] `ObservationReportHandler.checkThreatAlert(int)` 추가
- [x] `tickAutonomousObservation()` 에서 `checkThreatAlert` 우선 반환 연결
- [ ] `CompanionTaskChainTest` 6개 통과
- [ ] `ObservationThreatAlertTest` 6개 통과
- [ ] 기존 테스트 회귀 없음 (BuildResultIntegrationTest, EntityBreakdownTest 등)
- [ ] 전체 빌드 통과

**예상 시간**: 60-90분
