# TASK 07: AgentLoop 를 CompanionBrain 과 CompanionInteractionRuntime 에 연결

## 목표
새로 만든 `AgentLoop` 를 실제로 사용하도록 기존 코드를 수정합니다.

## 수정할 파일 2개

---

## 1. `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java`

### 변경 내용: AgentLoop 필드 추가 + tick 에서 호출

기존 파일 상단에 필드 추가:
```java
// 기존 필드들 아래에 추가
private final dev.aicompanion.mod.agent.AgentLoop agentLoop = new dev.aicompanion.mod.agent.AgentLoop();
```

`tickServer` 메서드에서 마지막 부분(hazardLevel 체크 위) 에 추가:
```java
// AgentLoop tick (도구 실행 상태 처리)
this.agentLoop.tick(companion);
```

`agentLoop()` 접근자 추가:
```java
public dev.aicompanion.mod.agent.AgentLoop agentLoop() {
    return this.agentLoop;
}
```

---

## 2. `src/main/java/dev/aicompanion/mod/dialogue/CompanionInteractionRuntime.java`

### 변경 내용: AgentLoop 를 통해 입력 처리

`handlePlayerUtterance` 메서드를 수정합니다:

현재:
```java
if (!ASYNC_DIALOGUE.tryHandle(companion, sender, normalizedText, source)) {
    DIALOGUE_SYSTEM.handlePlayerChat(companion, sender, normalizedText);
}
```

변경 후:
```java
// AgentLoop 가 활성화된 경우 에이전트 방식으로 처리
companion.getBrain().agentLoop().handleInput(companion, sender, normalizedText);
// 기존 방식은 AgentLoop 가 비활성(API 키 없음 등)일 때 fallback 으로 유지
// if (!ASYNC_DIALOGUE.tryHandle(companion, sender, normalizedText, source)) {
//     DIALOGUE_SYSTEM.handlePlayerChat(companion, sender, normalizedText);
// }
```

> 주의: `companion.getBrain()` 메서드가 `CompanionEntity` 에 있어야 합니다.
> `CompanionEntity.java` 에서 `getBrain()` 또는 `getCompanionBrain()` 이 존재하는지 확인하고,
> 없으면 `CompanionEntity` 에 `public CompanionBrain getCompanionBrain()` 추가.

---

## 확인 사항
1. 컴파일 오류 없을 것
2. `AgentLoop` 는 서버 인스턴스당 companion 별로 `AgentSession` 을 관리함
3. 기존 `ASYNC_DIALOGUE`, `DIALOGUE_SYSTEM` 은 제거하지 말고 주석 처리만 할 것 (나중에 fallback 용)
