package dev.aicompanion.mod.memory.prediction;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;

public final class DangerPredictor {
    public static final int DANGER_MEMORY_RADIUS = 32;

    private DangerPredictor() {
    }

    public static double predictDanger(MemorySystem memorySystem, BlockPos pos) {
        if (memorySystem == null || pos == null) {
            return 0.0D;
        }
        long matches = memorySystem.snapshot().stream()
            .filter(event -> event.position() != null && horizontalDistance(event.position(), pos) <= DANGER_MEMORY_RADIUS)
            .filter(DangerPredictor::isDangerEvent)
            .count();
        return Math.min(1.0D, matches / 5.0D);
    }

    private static double horizontalDistance(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static boolean isDangerEvent(MemoryEvent event) {
        if (event == null) {
            return false;
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(java.util.Locale.ROOT);
        return event.type() == MemoryEventType.HAZARD || summary.contains("combat") || summary.contains("hostile") || summary.contains("danger");
    }
}
