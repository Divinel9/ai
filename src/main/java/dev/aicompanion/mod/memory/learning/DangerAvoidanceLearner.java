package dev.aicompanion.mod.memory.learning;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class DangerAvoidanceLearner {
    public static final long DANGER_MEMORY_TTL = 72000L;
    private static final int DANGER_REPEAT_THRESHOLD = 3;

    private DangerAvoidanceLearner() {
    }

    public static String learnDangerAvoidance(List<MemoryEvent> events, BlockPos dangerPos, String dangerType, long currentTick) {
        if (events == null || dangerPos == null || dangerType == null || dangerType.isBlank()) {
            return "";
        }
        int repeats = (int) events.stream()
            .filter(event -> event != null && event.type() == MemoryEventType.HAZARD)
            .filter(event -> event.position() != null && event.position().isWithinDistance(dangerPos, 2.0D))
            .filter(event -> currentTick - event.gameTime() <= DANGER_MEMORY_TTL)
            .filter(event -> event.summary().toLowerCase(java.util.Locale.ROOT).contains(dangerType.toLowerCase(java.util.Locale.ROOT)))
            .count();
        return repeats >= DANGER_REPEAT_THRESHOLD
            ? "memory:avoid:type=" + sanitize(dangerType) + ":pos=" + compact(dangerPos)
            : "";
    }

    private static String sanitize(String token) {
        return token.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    private static String compact(BlockPos pos) {
        return pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
    }
}
