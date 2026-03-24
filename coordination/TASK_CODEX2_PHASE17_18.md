# CODEX2 Phase 17+18 작업 지시서: 하드코딩 제거

**담당 도메인**: 채집/채굴 (GatherController, DigController, KoreanIntentHeuristics 채굴 분기)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## ⚠️ 이번 Phase의 목적

Phase 11-16에서 **설계 규칙을 위반**한 하드코딩을 제거한다.

**위반된 규칙 (DESIGN.md):**
> 하드코딩 금지: 단어 목록은 반드시 RegistryLexicon에

---

## [A] KoreanIntentHeuristics 채굴/채집 분기 정리

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 현재 상태 확인
```bash
grep -n "철광석 캐와\|다이아 캐줘\|나무 좀 가져와\|목재 구해줘\|바닥 아이템\|동굴 탐험\|흑요석" \
  src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java | head -20
```

### 작업: RegistryLexicon에 채굴/채집 키워드 메서드 추가

```java
// RegistryLexicon.java 에 추가:

public static boolean matchesGatherResource(String text) {
    return containsAny(text,
        "철광석 캐와", "금광석 찾아", "다이아 캐줘", "에메랄드 캐",
        "흑요석 캐줘", "청금석 모아줘", "동굴 탐험해줘", "지하 파줘",
        "광산 더 깊이 파줘"
    );
}

public static boolean matchesChopTree(String text) {
    return containsAny(text,
        "나무 좀 가져와", "목재 구해줘", "원목 모아줘",
        "나무 베줘", "나무 잘라줘"
    );
}

public static boolean matchesPickupDrops(String text) {
    return containsAny(text,
        "바닥 아이템 다 줍자", "떨어진 거 줍자", "바닥 아이템 수거해",
        "드롭 다 모아줘"
    );
}
```

#### KoreanIntentHeuristics 수정

```java
// 인라인 has() → RegistryLexicon 메서드로 교체
if (RegistryLexicon.matchesGatherResource(text)) return Optional.of(gatherResourceIntent(...));
if (RegistryLexicon.matchesChopTree(text)) return Optional.of(chopTreeIntent(...));
if (RegistryLexicon.matchesPickupDrops(text)) return Optional.of(pickupDropsIntent(...));
```

---

## [B] GatherController/DigController 응답 문자열 정리

파일: `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
파일: `src/main/java/dev/aicompanion/mod/build/DigController.java`

### 현재 상태 확인
```bash
grep -n "notifyOwner\|Text.literal" \
  src/main/java/dev/aicompanion/mod/gather/GatherController.java \
  src/main/java/dev/aicompanion/mod/build/DigController.java | grep -v "//.*notifyOwner" | head -30
```

### 작업
**제거 대상 (자연어 응답):**
```java
// ❌ 자연스러운 한국어 문장 하드코딩
notifyOwner(companion, "땅 갈기 완료");
notifyOwner(companion, "씨앗 심기 완료");
notifyOwner(companion, "채집 완료: " + query + " 다 모았어요!");
```

**유지 대상 (상태/수치 알림):**
```java
// ✅ 수치가 포함된 진행 상태 알림은 허용
notifyOwner(companion, "철광석 " + count + "/" + target + " 진행");
notifyOwner(companion, "채굴 완료: " + collected + "개");
```

---

## [C] LOW_PRIORITY_ITEMS 상수 RegistryLexicon 이전

Phase 15+16에서 `GatherController`에 추가된:
```java
private static final Set<String> LOW_PRIORITY_ITEMS = Set.of(
    "gravel", "sand", "dirt", "cobblestone", "netherrack"
);
```

이것을 RegistryLexicon으로 이전:
```java
// RegistryLexicon.java:
public static boolean isLowPriorityGatherItem(String itemId) {
    return containsAny(itemId, "gravel", "sand", "dirt", "cobblestone", "netherrack");
}
```

GatherController는 `RegistryLexicon.isLowPriorityGatherItem(itemId)` 호출로 교체.

---

## [D] 테스트 정합성 유지

기존 NLU 테스트(`matchesPhase13GatherGoldenExamples`, `matchesPhase15GatherGoldenExamples`)가 RegistryLexicon 기반으로 교체 후에도 동일하게 통과해야 한다.

```bash
./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel
./gradlew test --tests "dev.aicompanion.mod.dialogue.*" --no-parallel
```

---

## [E] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

---

## 체크리스트

- [x] [A] KoreanIntentHeuristics 채굴/채집 인라인 키워드 → RegistryLexicon 메서드로 이전
- [x] [B] GatherController/DigController 자연어 응답 문자열 제거 (수치 알림만 유지)
- [x] [C] LOW_PRIORITY_ITEMS → RegistryLexicon.isLowPriorityGatherItem() 이전
- [x] [D] 기존 NLU/채굴 테스트 전원 통과 확인
- [x] [E] `./gradlew test` 전체 통과

**예상 시간**: 40-55분

## 실행 결과

- `RegistryLexicon`에 `matchesGatherResource()`, `matchesChopTree()`, `matchesPickupDrops()`, `matchesResourceAreaSearch()`, `matchesDeeperMining()`, `isLowPriorityGatherItem()`를 추가해 Phase 11~16에서 흩어진 mining/gather 키워드와 저우선순위 드롭 판별을 중앙화했다.
- `KoreanIntentHeuristics`의 채굴/채집 분기는 인라인 `has(...)` 목록 대신 `RegistryLexicon` 기반으로 정리했고, `GatherController` / `DigController`는 자연어 owner chat을 제거하고 수치형 진행 상태 알림만 남겼다.
- 검증:
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.build.Dig*" --no-parallel` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.dialogue.NluGoldenSetTest" --no-parallel` 통과
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew test --tests "dev.aicompanion.mod.dialogue.*" --no-parallel` 는 fresh daemon bootstrap 시점에 sandbox socket 정책으로 차단됐지만, 이후
  - `GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel` 전체 통과로 NLU golden set 포함 전역 테스트를 다시 확인했다.
