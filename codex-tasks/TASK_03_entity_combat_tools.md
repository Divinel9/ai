# TASK 03: 엔티티 탐색 / 전투 / 도주 도구 구현

## 목표
엔티티 관련 세 가지 도구를 구현합니다.

## 관련 Minecraft API

```java
// 범위 내 엔티티 탐색
Box searchBox = Box.of(companion.getPos(), radius * 2.0, radius * 2.0, radius * 2.0);
List<LivingEntity> entities = companion.getWorld().getEntitiesByClass(
    LivingEntity.class,
    searchBox,
    e -> e != companion && e.isAlive()
);

// 엔티티 타입 이름
String typePath = entity.getType().getId().getPath(); // 예: "zombie", "cow"

// 가장 가까운 엔티티 찾기
entities.stream()
    .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(companion)))

// 공격 대상 설정
companion.setTarget(targetEntity);  // 공격 시작
companion.setTarget(null);          // 공격 중단

// 플레이어 쪽으로 이동
companion.getNavigation().startMovingTo(player, 1.5);
```

## 구현할 파일 3개

---

### 1. `src/main/java/dev/aicompanion/mod/agent/tool/impl/FindEntityTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    String entityType = params.get("entity_type").getAsString().toLowerCase();
    int radius = params.has("radius") ? Math.min(32, params.get("radius").getAsInt()) : 16;

    Box box = Box.of(companion.getPos(), radius * 2.0, radius * 2.0, radius * 2.0);
    List<LivingEntity> found = companion.getWorld().getEntitiesByClass(
        LivingEntity.class, box,
        e -> e != companion && e.isAlive()
            && e.getType().getId().getPath().contains(entityType)
    );

    if (found.isEmpty()) {
        return new ToolResult("", "find_entity", false, "범위 내 " + entityType + " 없음");
    }

    LivingEntity nearest = found.stream()
        .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(companion)))
        .orElseThrow();
    BlockPos pos = nearest.getBlockPos();
    return new ToolResult("", "find_entity", true,
        entityType + " 발견: " + pos.toShortString()
        + " (거리: " + (int)companion.distanceTo(nearest) + "블록)"
        + " | 총 " + found.size() + "마리");
}
```

---

### 2. `src/main/java/dev/aicompanion/mod/agent/tool/impl/AttackTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    String entityType = params.get("entity_type").getAsString().toLowerCase();
    int radius = params.has("radius") ? Math.min(20, params.get("radius").getAsInt()) : 8;

    Box box = Box.of(companion.getPos(), radius * 2.0, radius * 2.0, radius * 2.0);
    List<LivingEntity> targets = companion.getWorld().getEntitiesByClass(
        LivingEntity.class, box,
        e -> e != companion && e.isAlive()
            && e.getType().getId().getPath().contains(entityType)
    );

    if (targets.isEmpty()) {
        return new ToolResult("", "attack", false, "범위 내 " + entityType + " 없음");
    }

    LivingEntity target = targets.stream()
        .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(companion)))
        .orElseThrow();

    companion.setTarget(target);
    companion.getNavigation().startMovingTo(target, 1.3);
    return new ToolResult("", "attack", true,
        entityType + " 공격 시작 (위치: " + target.getBlockPos().toShortString() + ")");
}
```

---

### 3. `src/main/java/dev/aicompanion/mod/agent/tool/impl/FleeTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    companion.setTarget(null); // 공격 대상 해제

    if (player != null) {
        companion.getNavigation().startMovingTo(player, 1.5);
        return new ToolResult("", "flee", true, "플레이어 쪽으로 도망 중");
    }

    // 플레이어 없으면 현재 이동 방향 반대로
    companion.getNavigation().stop();
    return new ToolResult("", "flee", true, "도망 완료 (제자리 대기)");
}
```

## 필요한 import 추가
```java
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
```
