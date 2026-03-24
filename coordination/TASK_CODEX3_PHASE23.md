# CODEX3 Phase 23 작업 지시서 (25-35분)

**담당 도메인**: 건설 (BuildController, task/CompanionTask)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 설계 원칙 (반드시 준수)

- **RegistryLexicon**에 한국어 구문 목록 추가 금지. 동의어→ID 매핑(`resolveEntity` 등)만 허용.
- **컨트롤러**에 자연어 문자열 직접 삽입 금지. 상태 코드형 알림만 허용 (`build:complete:N` 등).
- NLU 황금 테스트셋 추가 없음.

---

## 전제 확인

```bash
grep -n "shouldSkipPosition\|incrementFailureCount" src/main/java/dev/aicompanion/mod/build/BuildController.java | head -5
```

Phase 20 완료 확인: `shouldSkipPosition`, `incrementFailureCount` 구현 완료.

---

## [A] 건설 결과 요약 상태 코드 생성 헬퍼

파일: `src/main/java/dev/aicompanion/mod/build/BuildController.java`

### 목표
`CompanionTask.resultSummary`에 기록할 건설 결과를 상태 코드 형태로 생성.
배치 블록 수 / 목표 블록 수 / 중단 여부를 받아 `"build:complete:N"` 형식으로 반환.

### 구현

```java
/**
 * 건설 작업 결과를 resultSummary용 상태 코드로 변환한다.
 * - 완료: "build:complete:N"          (N = 배치된 블록 수)
 * - 부분: "build:partial:placed/total"
 * - 중단: "build:aborted:placed/total"
 */
static String buildResultCode(int placed, int total, boolean aborted) {
    if (aborted) return "build:aborted:" + placed + "/" + total;
    if (placed >= total) return "build:complete:" + placed;
    return "build:partial:" + placed + "/" + total;
}

/**
 * 상태 코드가 성공 완료(complete)를 나타내는지 판단.
 */
static boolean isBuildComplete(String resultCode) {
    return resultCode != null && resultCode.startsWith("build:complete:");
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/build/BuildResultCodeTest.java` (새로 생성)

```java
package dev.aicompanion.mod.build;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class BuildResultCodeTest {
    @Test
    void completeWhenPlacedEqualsTotal() {
        assertEquals("build:complete:10", BuildController.buildResultCode(10, 10, false));
    }

    @Test
    void completeWhenPlacedExceedsTotal() {
        assertEquals("build:complete:12", BuildController.buildResultCode(12, 10, false));
    }

    @Test
    void partialWhenPlacedLessThanTotal() {
        assertEquals("build:partial:5/10", BuildController.buildResultCode(5, 10, false));
    }

    @Test
    void abortedResultCode() {
        assertEquals("build:aborted:3/10", BuildController.buildResultCode(3, 10, true));
    }

    @Test
    void isBuildCompleteCheck() {
        assertTrue(BuildController.isBuildComplete("build:complete:10"));
        assertFalse(BuildController.isBuildComplete("build:partial:5/10"));
        assertFalse(BuildController.isBuildComplete("build:aborted:3/10"));
        assertFalse(BuildController.isBuildComplete(null));
    }
}
```

---

## [B] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX3 Phase 23 완료 업데이트.

---

## 체크리스트

- [x] [A] buildResultCode / isBuildComplete + BuildResultCodeTest
- [ ] [B] `./gradlew test` 전체 통과

**예상 시간**: 20-25분
