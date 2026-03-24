package dev.aicompanion.mod.gather;

import java.util.Map;
import net.minecraft.util.math.BlockPos;

record ChestMemorySnapshot(BlockPos position, Map<String, Integer> contents, String category, long lastSeenGameTime) {
    ChestMemorySnapshot {
        position = position == null ? BlockPos.ORIGIN : position;
        contents = contents == null ? Map.of() : Map.copyOf(contents);
        category = category == null ? "" : category;
        lastSeenGameTime = Math.max(0L, lastSeenGameTime);
    }
}
