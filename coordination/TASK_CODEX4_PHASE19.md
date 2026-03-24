# CODEX4 Phase 19 작업 지시서 (25-35분)

**담당 도메인**: 농사/동물/거래/유틸 (FarmingTaskController, AnimalTaskController)
**빌드 명령**: `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon`

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "matchesFarmForTrade\|matchesBreedAnimals\|matchesSleep" src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java | head -5
```

Phase 17+18 완료 확인:
- `RegistryLexicon.matchesFarmForTrade/BreedAnimals/Sleep` 등 추가 완료
- 컨트롤러 자연어 알림 제거 완료

---

## [A] 작물 회전 제안 개선

파일: `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java`

### 목표
최근 3회 연속 같은 작물 수확 시 다른 작물을 권장하는 헬퍼 추가.

### 구현

```java
private static final java.util.List<String> CROP_ROTATION_ORDER =
    java.util.List.of("wheat", "carrot", "potato", "beetroot");

static String suggestRotationCrop(java.util.List<String> recentHarvests) {
    if (recentHarvests == null || recentHarvests.size() < 3) return "";
    String last = recentHarvests.get(recentHarvests.size() - 1);
    boolean threeInARow = recentHarvests.subList(recentHarvests.size() - 3, recentHarvests.size())
        .stream().allMatch(last::equals);
    if (!threeInARow) return "";
    int idx = CROP_ROTATION_ORDER.indexOf(last);
    if (idx < 0) return "";
    return CROP_ROTATION_ORDER.get((idx + 1) % CROP_ROTATION_ORDER.size());
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/gather/FarmingCropRotationSuggestTest.java` (새로 생성)

```java
package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingCropRotationSuggestTest {
    @Test
    void suggestsNextCropAfterThreeWheat() {
        List<String> history = List.of("wheat", "wheat", "wheat");
        assertEquals("carrot", FarmingTaskController.suggestRotationCrop(history));
    }

    @Test
    void noSuggestionIfNotThreeInARow() {
        List<String> history = List.of("wheat", "carrot", "wheat");
        assertEquals("", FarmingTaskController.suggestRotationCrop(history));
    }

    @Test
    void wrapsAroundFromBeetrootToWheat() {
        List<String> history = List.of("beetroot", "beetroot", "beetroot");
        assertEquals("wheat", FarmingTaskController.suggestRotationCrop(history));
    }
}
```

---

## [B] NLU 황금 테스트셋: 농사/동물 +5개

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

```java
@Test
void matchesPhase19FarmGoldenExamples() {
    assertIntent("밀 수확해줘", "harvest_ripe");
    assertIntent("소 교배시켜줘", "breed_animals");
    assertIntent("양 털 깎아줘", "shear_sheep");
    assertIntent("주민한테 밀 팔아줘", "farm_for_trade");
    assertIntent("작물 언제 다 자라", "report_time_weather");
}
```

---

## [C] 빌드 통과 + STATE.md 업데이트

```bash
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --no-parallel --no-daemon
```

모든 테스트 통과 후 `coordination/STATE.md` CODEX4 Phase 19 완료 업데이트.

---

## 체크리스트

- [x] [A] suggestRotationCrop + FarmingCropRotationSuggestTest
- [x] [B] matchesPhase19FarmGoldenExamples (NluGoldenSetTest)
- [ ] [C] `./gradlew test` 전체 통과

**예상 시간**: 25-30분
