package dev.aicompanion.mod.task.quality;

import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class MemoryAccuracyChecker {
    public static final long MEMORY_STALE_TICKS = 24000L;

    public float checkAccuracy(List<MemoryRecord> memories, ServerWorld world) {
        if (memories == null || memories.isEmpty()) {
            return 0.0f;
        }
        long worldTime = world == null ? 0L : Math.max(0L, world.getTime());
        float total = 0.0f;
        for (MemoryRecord memory : memories) {
            if (memory == null) {
                continue;
            }
            total += accuracyFor(memory, worldTime);
        }
        return Math.max(0.0f, Math.min(1.0f, total / memories.size()));
    }

    private static float accuracyFor(MemoryRecord memory, long worldTime) {
        long age = Math.max(0L, worldTime - memory.recordedAtTick());
        float freshness = 1.0f - Math.min(1.0f, age / (float) MEMORY_STALE_TICKS);
        return memory.confirmed() ? freshness : freshness * 0.5f;
    }

    public record MemoryRecord(String kind, BlockPos position, long recordedAtTick, boolean confirmed) {
        public MemoryRecord {
            kind = kind == null ? "" : kind;
            position = position == null ? BlockPos.ORIGIN : position.toImmutable();
            recordedAtTick = Math.max(0L, recordedAtTick);
        }
    }
}
