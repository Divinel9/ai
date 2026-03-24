# CODEX4 Phase 17+18 작업 지시서: 하드코딩 제거

**담당 도메인**: 농사/동물/거래/유틸리티
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## ⚠️ 이번 Phase의 목적

Phase 11-16에서 **설계 규칙을 위반**한 하드코딩을 제거한다.

**위반된 규칙 (DESIGN.md):**
> 하드코딩 금지: 단어 목록은 반드시 RegistryLexicon에

---

## [A] KoreanIntentHeuristics 농사/거래/유틸 분기 정리

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 현재 상태 확인
```bash
grep -n "에메랄드 농사\|밀 팔아\|소 교배\|주크박스 틀어\|침대 써줘\|우유 짜줘\|작물 다 자랐어\|화로에 석탄\|종 쳐줘" \
  src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java | head -20
```

### 작업: RegistryLexicon에 농사/거래/유틸 키워드 메서드 추가

```java
// RegistryLexicon.java 에 추가:

public static boolean matchesFarmForTrade(String text) {
    return containsAny(text,
        "에메랄드 농사", "거래용 작물", "거래 준비해",
        "밀 팔아", "당근 팔아", "감자 팔아", "주민한테 팔아줘", "에메랄드 교환해줘"
    );
}

public static boolean matchesBreedAnimals(String text) {
    return containsAny(text,
        "소 교배시켜줘", "닭 번식시켜", "양 교배해",
        "소 너무 많아", "닭 줄여줘"
    );
}

public static boolean matchesShearSheep(String text) {
    return containsAny(text, "양털 깎아줘", "털 깎아", "양 깎아줘");
}

public static boolean matchesMilkCow(String text) {
    return containsAny(text, "우유 짜줘", "소젖 짜줘", "우유 얻어줘");
}

public static boolean matchesJukebox(String text) {
    return containsAny(text, "주크박스 틀어줘", "음악 틀어줘", "주크박스 멈춰");
}

public static boolean matchesRingBell(String text) {
    return containsAny(text, "종 울려줘", "종 쳐줘", "벨 울려줘");
}

public static boolean matchesSleep(String text) {
    return containsAny(text, "침대 써줘", "자줘", "잠 자줘", "침대 찾아줘");
}

public static boolean matchesCheckFarm(String text) {
    return containsAny(text, "작물 다 자랐어?", "밀 언제 수확해?", "작물 상태 확인해줘");
}

public static boolean matchesFurnaceFuel(String text) {
    return containsAny(text, "화로에 석탄 넣어줘", "화로 연료 넣어줘", "제련해줘");
}
```

#### KoreanIntentHeuristics 수정

```java
if (RegistryLexicon.matchesFarmForTrade(text)) return Optional.of(farmForTradeIntent(...));
if (RegistryLexicon.matchesBreedAnimals(text)) return Optional.of(breedIntent(...));
if (RegistryLexicon.matchesShearSheep(text)) return Optional.of(shearIntent(...));
if (RegistryLexicon.matchesMilkCow(text)) return Optional.of(milkIntent(...));
if (RegistryLexicon.matchesJukebox(text)) return Optional.of(jukeboxIntent(...));
if (RegistryLexicon.matchesRingBell(text)) return Optional.of(ringBellIntent(...));
if (RegistryLexicon.matchesSleep(text)) return Optional.of(sleepIntent(...));
if (RegistryLexicon.matchesCheckFarm(text)) return Optional.of(checkFarmIntent(...));
if (RegistryLexicon.matchesFurnaceFuel(text)) return Optional.of(furnaceFuelIntent(...));
```

---

## [B] FarmingTaskController/AnimalTaskController 응답 문자열 정리

파일: `src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java`
파일: `src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java`

### 작업
**제거 대상 (자연어 응답):**
```java
// ❌
notifyOwner(companion, "같은 작물을 3번 연속 수확했어요. 다른 작물로 바꿔볼까요?");
notifyOwner(companion, "소 개체 수가 25마리입니다. 교배를 잠시 중단하는 것을 권장해요.");
```

**유지 대상 (상태/수치):**
```java
// ✅
notifyOwner(companion, cropType + " 수확 완료: " + count + "개");
notifyOwner(companion, animalType + " 교배 완료");
```

---

## [C] TradeTaskController 응답 문자열 정리

파일: `src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java`

```bash
grep -n "notifyOwner\|Text.literal" \
  src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java | head -20
```

**제거 대상:** 자연어 문장 (`"거래를 계속 시도했지만 성사되지 않아서 포기할게요"` 등)
**유지 대상:** 수치 포함 상태 알림 (`"거래 완료: 에메랄드 " + count + "개 획득"`)

---

## [D] UtilityTaskController 응답 문자열 정리

파일: `src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java`

`sendMessage(Text.literal("<동료> 주크박스를 찾아볼게요!"))` 같은 자연어 응답 제거.
UI 알림이 필요하면 LLM이 처리하도록 leave.

---

## [E] 테스트 정합성 유지

기존 NLU 황금셋 테스트가 RegistryLexicon 기반 교체 후에도 통과해야 한다.

```bash
./gradlew test --tests "dev.aicompanion.mod.gather.*" --no-parallel
./gradlew test --tests "dev.aicompanion.mod.dialogue.*" --no-parallel
```

---

## [F] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

---

## 체크리스트

- [x] [A] KoreanIntentHeuristics 농사/거래/유틸 인라인 키워드 → RegistryLexicon 메서드로 이전
- [x] [B] FarmingTaskController/AnimalTaskController 자연어 응답 제거
- [x] [C] TradeTaskController 자연어 응답 제거
- [x] [D] UtilityTaskController 자연어 응답 제거
- [x] [E] 기존 테스트 전원 통과 확인
- [x] [F] `./gradlew test` 전체 통과

**예상 시간**: 40-55분
