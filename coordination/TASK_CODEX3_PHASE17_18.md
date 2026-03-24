# CODEX3 Phase 17+18 작업 지시서: 하드코딩 제거

**담당 도메인**: 건설/관찰 (BuildController, ObservationReportHandler, KoreanIntentHeuristics 건설 분기)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## ⚠️ 이번 Phase의 목적

Phase 11-16에서 **설계 규칙을 위반**한 하드코딩을 제거한다.

**위반된 규칙 (DESIGN.md):**
> 하드코딩 금지: 단어 목록은 반드시 RegistryLexicon에

---

## [A] KoreanIntentHeuristics 건설 분기 정리

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 현재 상태 확인
```bash
grep -n "이 집 모양 기억해\|구조물 복사해\|빠진 블록 채워줘\|구멍 막아줘\|지붕 올려줘\|바닥 깔아줘\|균열 수리" \
  src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java | head -20
```

### 작업: RegistryLexicon에 건설 키워드 메서드 추가

```java
// RegistryLexicon.java 에 추가:

public static boolean matchesSaveBlueprint(String text) {
    return containsAny(text,
        "이 집 모양 기억해", "구조물 복사해", "여기 건물 저장해",
        "청사진 저장해줘", "건물 기억해"
    );
}

public static boolean matchesRepairDamage(String text) {
    return containsAny(text,
        "여기 고쳐줘", "빠진 블록 채워줘", "구멍 막아줘",
        "균열 수리해줘", "부서진 곳 고쳐줘", "수리해줘"
    );
}

public static boolean matchesBuildStructure(String text) {
    return containsAny(text,
        "지붕 올려줘", "바닥 깔아줘", "창문 만들어줘", "문 달아줘",
        "작은 집 지어줘", "벽 세워줘", "다리 놓아줘"
    );
}

public static boolean matchesDigArea(String text) {
    return containsAny(text,
        "여기 블록 없애줘", "이 구조물 철거해줘", "파줘", "제거해줘"
    );
}
```

#### KoreanIntentHeuristics 수정

```java
if (RegistryLexicon.matchesSaveBlueprint(text)) return Optional.of(blueprintIntent(...));
if (RegistryLexicon.matchesRepairDamage(text)) return Optional.of(repairIntent(...));
if (RegistryLexicon.matchesBuildStructure(text)) return Optional.of(buildIntent(...));
if (RegistryLexicon.matchesDigArea(text)) return Optional.of(digAreaIntent(...));
```

---

## [B] BuildController 응답 문자열 정리

파일: `src/main/java/dev/aicompanion/mod/build/BuildController.java`

### 작업
**제거 대상 (자연어 응답):**
```java
// ❌
notifyOwner(companion, "연속 5회 블록 배치 실패로 건설 중단 (skipped obstacle)");
notifyOwner(companion, "건설 완료: " + this.activeSubaction);
```

**유지 대상 (수치/상태):**
```java
// ✅
notifyOwner(companion, "블록 배치 실패 " + count + "회");
notifyOwner(companion, "건설 완료: " + blockCount + "블록");
```

---

## [C] ObservationReportHandler pickObservationCompleteMessage 제거

Phase 15+16에서 추가된 `pickObservationCompleteMessage()` (5종 하드코딩) 제거.
관찰 완료 응답은 LLM `generatedReply`에서 나와야 한다.

```bash
grep -n "pickObservationCompleteMessage\|OBSERVATION_COMPLETE_MESSAGES" \
  src/main/java/dev/aicompanion/mod/observation/ObservationReportHandler.java
```

제거 후 `ObservationReportHandlerVarietyTest`도 삭제.

---

## [D] formatThreatLevelTag 문자열 상수화

`[위험]`, `[주의]` 태그는 로직이지 하드코딩이 아니므로 유지.
단, 한국어 태그 문자열은 상수로 분리:

```java
private static final String TAG_DANGER = "[위험] ";
private static final String TAG_CAUTION = "[주의] ";
```

---

## [E] 테스트 정합성 유지

기존 `ObservationReportHandlerPhase13Test`, NLU 건설 테스트가 RegistryLexicon 기반 교체 후에도 통과해야 한다.

```bash
./gradlew test --tests "dev.aicompanion.mod.build.*" --no-parallel
./gradlew test --tests "dev.aicompanion.mod.observation.*" --no-parallel
./gradlew test --tests "dev.aicompanion.mod.dialogue.*" --no-parallel
```

---

## [F] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

---

## 체크리스트

- [x] [A] KoreanIntentHeuristics 건설 인라인 키워드 → RegistryLexicon 메서드로 이전
- [x] [B] BuildController 자연어 응답 문자열 제거
- [x] [C] pickObservationCompleteMessage 하드코딩 제거 + 테스트 삭제
- [x] [D] 위협 태그 문자열 상수 분리
- [ ] [E] 기존 테스트 전원 통과 확인
- [ ] [F] `./gradlew test` 전체 통과

**예상 시간**: 40-55분
