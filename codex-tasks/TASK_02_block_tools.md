# TASK 02: 블록 탐색 / 캐기 / 놓기 도구 구현

## 목표
블록 관련 세 가지 도구를 구현합니다.

## 관련 Minecraft API

```java
// 블록 아이디로 Block 객체 얻기
Block block = Registries.BLOCK.get(Identifier.of("minecraft:diamond_ore"));

// BlockPos 순회
for (BlockPos pos : BlockPos.iterate(start, end)) { ... }

// 블록 상태 확인
BlockState state = world.getBlockState(pos);
Block blockAt = state.getBlock();
boolean isEmpty = state.isAir();

// 블록 캐기 (드롭 포함)
boolean broken = world.breakBlock(pos, true, companion);

// 블록 놓기
world.setBlockState(pos, block.getDefaultState());

// 거리 계산
double distSq = companion.getBlockPos().getSquaredDistance(targetPos);
// 4.5 블록 이내: distSq <= 4.5 * 4.5 = 20.25
```

## 구현할 파일 3개

---

### 1. `src/main/java/dev/aicompanion/mod/agent/tool/impl/FindBlockTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    String blockId = params.get("block_id").getAsString();
    int radius = params.has("radius") ? Math.min(32, params.get("radius").getAsInt()) : 16;

    Block target;
    try {
        target = Registries.BLOCK.get(Identifier.of(blockId));
    } catch (Exception e) {
        return new ToolResult("", "find_block", false, "알 수 없는 블록 ID: " + blockId);
    }

    BlockPos center = companion.getBlockPos();
    BlockPos found = null;
    double bestDist = Double.MAX_VALUE;

    for (BlockPos pos : BlockPos.iterate(
        center.add(-radius, -radius, -radius),
        center.add(radius, radius, radius)
    )) {
        if (companion.getWorld().getBlockState(pos).getBlock() == target) {
            double d = center.getSquaredDistance(pos);
            if (d < bestDist) {
                bestDist = d;
                found = pos.toImmutable();
            }
        }
    }

    if (found == null) {
        return new ToolResult("", "find_block", false, "범위 내 " + blockId + " 없음");
    }
    return new ToolResult("", "find_block", true,
        "블록 발견: " + found.toShortString() + " (거리: " + (int)Math.sqrt(bestDist) + "블록)");
}
```

---

### 2. `src/main/java/dev/aicompanion/mod/agent/tool/impl/BreakBlockTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    int x = params.get("x").getAsInt();
    int y = params.get("y").getAsInt();
    int z = params.get("z").getAsInt();
    BlockPos pos = new BlockPos(x, y, z);

    if (companion.getWorld().getBlockState(pos).isAir()) {
        return new ToolResult("", "break_block", false, "이미 없는 블록: " + pos.toShortString());
    }

    double distSq = companion.getBlockPos().getSquaredDistance(pos);
    if (distSq > 20.25) { // 4.5 블록보다 멀면
        companion.getNavigation().startMovingTo(x + 0.5, y, z + 0.5, 1.2);
        return new ToolResult("", "break_block", true, "접근 중: " + pos.toShortString() + " (다음 턴에 다시 시도)");
    }

    boolean broken = companion.getWorld().breakBlock(pos, true, companion);
    if (broken) {
        return new ToolResult("", "break_block", true, "블록 채굴 완료: " + pos.toShortString());
    }
    return new ToolResult("", "break_block", false, "채굴 실패: " + pos.toShortString());
}
```

---

### 3. `src/main/java/dev/aicompanion/mod/agent/tool/impl/PlaceBlockTool.java`

```java
private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
    int x = params.get("x").getAsInt();
    int y = params.get("y").getAsInt();
    int z = params.get("z").getAsInt();
    String blockId = params.get("block_id").getAsString();
    BlockPos pos = new BlockPos(x, y, z);

    Block block;
    try {
        block = Registries.BLOCK.get(Identifier.of(blockId));
    } catch (Exception e) {
        return new ToolResult("", "place_block", false, "알 수 없는 블록: " + blockId);
    }

    if (!companion.getWorld().getBlockState(pos).isAir()) {
        return new ToolResult("", "place_block", false, "이미 블록이 있음: " + pos.toShortString());
    }

    double distSq = companion.getBlockPos().getSquaredDistance(pos);
    if (distSq > 20.25) {
        companion.getNavigation().startMovingTo(x + 0.5, y, z + 0.5, 1.0);
        return new ToolResult("", "place_block", true, "접근 중 (다음 턴에 다시 시도)");
    }

    companion.getWorld().setBlockState(pos, block.getDefaultState());
    return new ToolResult("", "place_block", true, blockId + " 설치 완료: " + pos.toShortString());
}
```

## 필요한 import 추가
```java
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
```
