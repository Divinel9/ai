# CODEX1 Phase 17+18 작업 지시서: 하드코딩 제거

**담당 도메인**: 전투 (CombatController, KoreanIntentHeuristics 전투 분기)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## ⚠️ 이번 Phase의 목적

Phase 11-16에서 **설계 규칙을 위반**한 하드코딩을 제거한다.

**위반된 규칙 (DESIGN.md):**
> 하드코딩 금지: 단어 목록은 반드시 RegistryLexicon에

**잘못된 패턴 (제거 대상):**
```java
// ❌ KoreanIntentHeuristics 안에 키워드 인라인 박기
if (has(text, "싸움 멈춰", "전투 끝내", "물러서", "공격 중단"))

// ❌ Controller 안에 응답 문자열 직접 박기
owner.sendMessage(Text.literal("<동료> 체력이 너무 낮아서 잠시 후퇴할게요!"), false);
```

**올바른 패턴:**
```java
// ✅ RegistryLexicon에서 키워드 참조
if (RegistryLexicon.matchesStopCombat(text))

// ✅ LLM generatedReply 사용 (또는 RegistryLexicon 문구 풀)
// notifyOwner는 간단한 상태 알림에만 사용, 자연어 응답은 LLM이 생성
```

---

## [A] KoreanIntentHeuristics 전투 분기 정리

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 현재 상태 확인
```bash
grep -n "싸움 멈춰\|전투 끝내\|물러서\|빠르게 처리해\|방어적으로\|내 앞에서 막아줘" \
  src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java | head -20
```

### 작업
Phase 13+14, Phase 15+16에서 `has()` 인라인으로 추가된 **전투 관련 키워드들**을 모두 RegistryLexicon으로 이전.

#### RegistryLexicon에 추가할 메서드들

```java
// RegistryLexicon.java 에 추가:

public static boolean matchesStopCombat(String text) {
    return containsAny(text,
        "싸움 멈춰", "전투 끝내", "공격 중단", "전투 포기", "잠깐 멈춰봐",
        "싸우지 마", "공격 그만", "물러서", "전투 중단", "이제 안전해",
        "체력이 반 이하면 도망가", "전투 다 끝났어"
    );
}

public static boolean matchesCombatStyle(String text) {
    return containsAny(text,
        "더 공격적으로", "빠르게 처리해", "밀어붙여", "aggressive",
        "같이 싸워", "조심해서 싸워", "천천히 싸워", "방어적으로",
        "활 들고 싸워", "방패로 막으면서", "원거리로"
    );
}

public static boolean matchesProtectPlayer(String text) {
    return containsAny(text,
        "나 지켜줘", "보호해줘", "막아줘", "내 앞에서 막아줘",
        "나 대신 맞아줘", "날 막아줘", "나 대신 싸워"
    );
}

private static boolean containsAny(String text, String... keywords) {
    for (String kw : keywords) {
        if (text.contains(kw)) return true;
    }
    return false;
}
```

#### KoreanIntentHeuristics 수정

```java
// 기존 인라인 has() 호출을 RegistryLexicon 메서드로 교체:
if (RegistryLexicon.matchesStopCombat(text))
    return Optional.of(simpleFree(..., "stop_combat", ...));

if (RegistryLexicon.matchesCombatStyle(text))
    return Optional.of(combatStyleIntent(text, safeOriginal));

if (RegistryLexicon.matchesProtectPlayer(text))
    return Optional.of(simpleFree(..., "protect_player", ...));
```

---

## [B] CombatController 하드코딩 응답 문자열 제거

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 현재 상태 확인
```bash
grep -n "Text.literal\|notifyOwner" src/main/java/dev/aicompanion/mod/combat/CombatController.java | head -20
```

### 작업
`notifyOwner`에 **상태 알림**(위치/수량/진행도)은 유지, **자연어 응답**은 제거.

**제거 대상 (자연어 응답):**
```java
// ❌ 이런 것들 제거
notifyOwner(companion, "체력이 너무 낮아서 잠시 후퇴할게요!");
notifyOwner(companion, "크리퍼 있어요! 우선 처리할게요");
notifyOwner(companion, "활 쏘는 놈이라 옆으로 돌아갈게요");
```

**유지 대상 (상태 알림):**
```java
// ✅ 이런 간단한 상태 알림은 허용
notifyOwner(companion, "전투 완료: " + defeatCount + "마리 처치");
```

**자연어 응답은** LLM이 AgentLoop를 통해 생성하도록 남겨둔다. CombatController는 상태 변경만 처리.

---

## [C] AsyncDialogueOrchestrator pickCombatCompleteMessage 제거

파일: `src/main/java/dev/aicompanion/mod/dialogue/AsyncDialogueOrchestrator.java`

Phase 15+16에서 추가된 `pickCombatCompleteMessage()` (5종 하드코딩 문자열) 제거.
전투 완료 응답은 LLM `generatedReply`에서 나와야 한다.

```bash
grep -n "pickCombatCompleteMessage\|COMBAT_COMPLETE_MESSAGES" \
  src/main/java/dev/aicompanion/mod/dialogue/AsyncDialogueOrchestrator.java
```

제거 후 해당 테스트(`AsyncDialogueOrchestratorVarietyTest`)도 삭제.

---

## [D] 테스트 정합성 유지

`KoreanIntentHeuristicsPhase13CombatTest`, `KoreanIntentHeuristicsPhase15CombatTest` 등 기존 NLU 테스트는 RegistryLexicon 기반으로 교체 후에도 동일하게 통과해야 한다.

```bash
./gradlew test --tests "dev.aicompanion.mod.combat.*" --no-parallel
./gradlew test --tests "dev.aicompanion.mod.dialogue.*" --no-parallel
```

---

## [E] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

완료 후:
- `coordination/STATE.md` CODEX1 Phase 17+18 완료 업데이트

---

## 체크리스트

- [x] [A] KoreanIntentHeuristics 전투 분기 인라인 키워드 → RegistryLexicon 메서드로 이전
- [x] [B] CombatController 자연어 응답 문자열 제거 (상태 알림만 유지)
- [x] [C] pickCombatCompleteMessage 하드코딩 제거 + 테스트 삭제
- [x] [D] 기존 NLU/전투 테스트 전원 통과 확인
- [x] [E] `./gradlew test` 전체 통과

**예상 시간**: 40-55분
