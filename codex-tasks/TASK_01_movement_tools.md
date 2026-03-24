# TASK 01: 이동 도구 구현

## 목표
세 가지 이동 관련 도구를 구현합니다.

## 프로젝트 정보
- Minecraft Fabric Mod, MC 1.21.4, Java 21
- 엔티티 타입: `CompanionEntity extends PathAwareEntity`
- 이동은 `entity.getNavigation()` 을 통해 처리됩니다

## 구현할 파일 3개

---

### 1. `src/main/java/dev/aicompanion/mod/agent/tool/impl/MoveToTool.java`

`execute` 메서드의 TODO 부분을 구현하세요:

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    int x = params.get("x").getAsInt();
    int y = params.get("y").getAsInt();
    int z = params.get("z").getAsInt();
    double speed = params.has("speed") ? params.get("speed").getAsDouble() : 1.0;
    speed = Math.min(2.0, Math.max(0.5, speed));

    try {
        companion.getNavigation().startMovingTo(x + 0.5, y, z + 0.5, speed);
        return new ToolResult("", "move_to", true, "이동 시작: " + x + "," + y + "," + z);
    } catch (Exception e) {
        return new ToolResult("", "move_to", false, "이동 실패: " + e.getMessage());
    }
}
```

---

### 2. `src/main/java/dev/aicompanion/mod/agent/tool/impl/FollowPlayerTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    if (player == null) {
        return new ToolResult("", "follow_player", false, "따라갈 플레이어 없음");
    }
    companion.getBehaviorSettings().setCurrentDirective(
        dev.aicompanion.mod.behavior.CompanionDirective.FOLLOW_PLAYER
    );
    companion.getNavigation().startMovingTo(player, 1.2);
    return new ToolResult("", "follow_player", true, "플레이어 따라가기 시작");
}
```

---

### 3. `src/main/java/dev/aicompanion/mod/agent/tool/impl/StopMovingTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    companion.getNavigation().stop();
    companion.getBehaviorSettings().setCurrentDirective(
        dev.aicompanion.mod.behavior.CompanionDirective.WAIT
    );
    return new ToolResult("", "stop_moving", true, "이동 정지");
}
```

## 확인 사항
- `ToolResult` 생성자: `new ToolResult(callId, toolName, success, output)`
- `callId` 는 빈 문자열 `""` 사용 (AgentLoop 가 실제 callId 로 교체함)
- `companion.getNavigation()` 은 절대 null 이 아님
- 컴파일 오류 없어야 함
