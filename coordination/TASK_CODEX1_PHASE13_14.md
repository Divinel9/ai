# CODEX1 Phase 13+14 작업 지시서 (50-70분)

**담당 도메인**: 전투 (CombatController, KoreanIntentHeuristics 전투 섹션)
**빌드 명령**: `./gradlew test` (전체 통과 필수)

---

## 전제 확인 (시작 전 필독)

```bash
grep -n "kitingMode\|lockedTarget\|shouldEnterKitingMode" src/main/java/dev/aicompanion/mod/combat/CombatController.java | head -20
```

Phase 11+12 완료 확인:
- `lockedTarget`, `targetLockTicks` 필드 존재
- `shouldEnterKitingMode`, `nextKitingDirectionTick` 구현 완료
- `CombatControllerKitingTest`, `CombatControllerMultiTargetTest` 통과

---

## [A] 전투 메모리 강화: MemorySystem COMBAT 이벤트 기록

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
전투 결과를 MemorySystem에 기록하여 LLM과 AgentLoop가 전투 이력을 활용할 수 있게 한다.

### 구현 사항

1. **전투 완료 시 기록** (`onCombatSuccess` 또는 `tickCombatCompletion` 내):
```java
companion.getMemorySystem().record(
    MemoryEventType.COMBAT,
    "전투 완료: " + buildCombatMemorySummary(this.defeatCount, this.defeatedTypes, this.lootCount, ""),
    3,
    companion.getWorld().getTime(),
    companion.getBlockPos()
);
companion.getMemorySystem().recordActionOutcome(
    "combat",
    true,
    companion.getWorld().getTime(),
    companion.getBlockPos(),
    "defeated=" + this.defeatCount + " types=" + this.defeatedTypes
);
```

2. **전투 실패 (도망/체력 위기) 시 기록**:
```java
companion.getMemorySystem().record(
    MemoryEventType.COMBAT,
    "전투 중단: 체력 부족으로 후퇴 (남은 체력=" + (int)(companion.getHealth()) + ")",
    2,
    companion.getWorld().getTime(),
    companion.getBlockPos()
);
```

### 확인
```bash
grep -n "MemoryEventType.COMBAT\|recordActionOutcome.*combat" src/main/java/dev/aicompanion/mod/combat/CombatController.java
```

---

## [B] 체력 30% 이하 자동 후퇴 + 알림

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
전투 중 체력이 30% 이하가 되면 자동으로 후퇴하고 주인에게 알림을 보낸다.

### 구현 사항

`tick()` 메서드 내 전투 타겟 선택 부분에 추가:

```java
private static final float AUTO_RETREAT_HEALTH_RATIO = 0.30F;
private static final int AUTO_RETREAT_NOTIFY_COOLDOWN = 200; // 10초
private int lastRetreatNotifyTick = 0;

// tick() 내 전투 중 체력 체크:
float healthRatio = companion.getHealth() / companion.getMaxHealth();
if (healthRatio <= AUTO_RETREAT_HEALTH_RATIO && shouldAutoRetreat(companion)) {
    if (companion.getWorld().getTime() - this.lastRetreatNotifyTick > AUTO_RETREAT_NOTIFY_COOLDOWN) {
        notifyOwner(companion, "체력이 너무 낮아서 잠시 후퇴할게요!");
        this.lastRetreatNotifyTick = (int) companion.getWorld().getTime();
    }
    companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.SURVIVAL_RECOVER);
    resetTransientCombatState();
    return;
}

private static boolean shouldAutoRetreat(CompanionEntity companion) {
    // 주인이 근처에 있고 직접 명령받지 않은 경우에만 자동 후퇴
    ServerPlayerEntity owner = companion.getOwnerPlayer();
    return owner != null && companion.squaredDistanceTo(owner) < 100.0D; // 10블록 이내
}
```

### 테스트
파일: `src/test/java/dev/aicompanion/mod/combat/CombatControllerAutoRetreatTest.java` (새로 생성)

```java
package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CombatControllerAutoRetreatTest {
    @Test
    void triggersAutoRetreatAtThirtyPercentHealth() {
        assertTrue(CombatController.shouldAutoRetreatForTest(6.0F, 20.0F));  // 30%
        assertTrue(CombatController.shouldAutoRetreatForTest(5.0F, 20.0F));  // 25%
        assertFalse(CombatController.shouldAutoRetreatForTest(7.0F, 20.0F)); // 35%
        assertFalse(CombatController.shouldAutoRetreatForTest(20.0F, 20.0F)); // 100%
    }
}
```

`CombatController`에 테스트 헬퍼 추가:
```java
static boolean shouldAutoRetreatForTest(float health, float maxHealth) {
    return health / maxHealth <= AUTO_RETREAT_HEALTH_RATIO;
}
```

---

## [C] 전투 스타일 명령 NLU 강화

파일: `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`

### 목표
Phase 11에서 추가된 전투 스타일 NLU를 20개 변형으로 확장.

### 추가할 표현 (현재 조건 has() 안에 추가)

**stop_combat 표현 추가** (line 107):
```
"싸움 멈춰", "전투 끝내", "공격 중단", "전투 포기", "잠깐 멈춰봐",
"싸우지 마", "공격 그만", "물러서"
```

**combat_style 표현 추가** (line 110):
```
"빠르게 처리해", "밀어붙여", "aggressive", "같이 싸워",
"조심해서 싸워", "천천히 싸워", "방어적으로"
```

**protect_player 표현 추가** (line 108):
```
"내 앞에서 막아줘", "나 대신 맞아줘", "날 막아줘"
```

### 테스트 추가

파일: `src/test/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristicsPhase13CombatTest.java` (새로 생성)

```java
package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsPhase13CombatTest {
    private final KoreanTextNormalizer norm = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics h = new KoreanIntentHeuristics();

    private String subaction(String text) {
        return h.infer(norm.normalize(text), text).orElseThrow().subaction().orElseThrow();
    }

    @Test
    void additionalStopCombatVariants() {
        assertEquals("stop_combat", subaction("싸움 멈춰"));
        assertEquals("stop_combat", subaction("전투 끝내"));
        assertEquals("stop_combat", subaction("물러서"));
    }

    @Test
    void additionalCombatStyleVariants() {
        assertEquals("combat_style", subaction("빠르게 처리해"));
        assertEquals("combat_style", subaction("방어적으로"));
    }

    @Test
    void additionalProtectVariants() {
        assertEquals("protect_player", subaction("내 앞에서 막아줘"));
        assertEquals("protect_player", subaction("날 막아줘"));
    }
}
```

---

## [D] `resetTransientCombatState()` 안전성 강화

파일: `src/main/java/dev/aicompanion/mod/combat/CombatController.java`

### 목표
전투 상태 초기화 시 null 안전 처리 및 메모리 누수 방지.

### 현재 구현 확인
```bash
grep -n "resetTransientCombatState\|defeatCount\|defeatedTypes\|pendingLoot" src/main/java/dev/aicompanion/mod/combat/CombatController.java | head -20
```

### 추가 구현
`resetTransientCombatState()` 내부에 추가:
```java
// pendingLoot 정리
this.pendingLootAnchor = null;
this.pendingLootCollectedEntities = 0;
// 최근 타겟 정보 보존 (메모리 기록에 사용)
// this.lastTargetUuid 는 초기화하지 않음 (메모리 기록용)
```

---

## [E] NLU 황금 테스트셋 +10

파일: `src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java`

### 목표
전투 관련 NLU 황금 케이스 10개 추가. 기존 파일에 새 `@Test` 메서드 추가:

```java
@Test
void matchesPhase13CombatGoldenExamples() {
    assertIntent("크리퍼 조심해 너무 가까이 가지 마", "attack_target");
    assertIntent("좀비한테 맞지 말고 뒤에서 때려", "attack_target");
    assertIntent("전투 중단, 체력 아껴", "stop_combat");
    assertIntent("같이 싸워줘", "combat_style");
    assertIntent("이제 안전해 전투 끝", "stop_combat");
    assertIntent("스켈레톤이 화살 쏘고 있어 조심해", "attack_target");
    assertIntent("저 위더 스켈레톤부터 처리해", "attack_target");
    assertIntent("전투 후 드랍 아이템 꼭 챙겨", "loot_after_combat");
    assertIntent("체력이 반 이하면 도망가", "stop_combat");
    assertIntent("방패 들고 싸워", "combat_style");
}
```

`assertIntent` 헬퍼는 기존 파일에 이미 있거나 패턴 참고.

---

## [F] 빌드 통과 + STATE.md 업데이트

```bash
./gradlew test
```

모든 테스트 통과 확인 후:
- `coordination/STATE.md` 에서 CODEX1 Phase 13+14 완료로 업데이트
- 새로 추가한 테스트 파일 목록 기록

---

## 체크리스트

- [x] [A] CombatController에 MemorySystem COMBAT 이벤트 기록
- [x] [B] 체력 30% 자동 후퇴 + 알림 구현
- [x] [B] CombatControllerAutoRetreatTest 작성 및 통과
- [x] [C] NLU stop_combat/combat_style/protect 변형 +8개
- [x] [C] KoreanIntentHeuristicsPhase13CombatTest 작성 및 통과
- [x] [D] resetTransientCombatState 안전성 강화
- [x] [E] NluGoldenSetTest에 전투 케이스 +10개
- [x] [F] `./gradlew test` 전체 통과

**예상 시간**: 55-65분
