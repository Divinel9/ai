package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class AutoDangerWarner {
    public static final double HIGH_DANGER_THRESHOLD = 0.7D;
    private static final long WARNING_COOLDOWN_TICKS = 200L;
    private static final double CRITICAL_THREAT_THRESHOLD = 0.85D;
    private static final String WARNING_PREFIX = "warning:danger";
    private final Map<String, Long> lastWarningTick = new HashMap<>();

    public Optional<String> generateWarning(CompanionEntity companion, int threatScore) {
        int normalizedThreat = Math.max(0, Math.min(100, threatScore));
        double normalizedDouble = normalizedThreat / 100.0D;
        if (companion == null || normalizedDouble < HIGH_DANGER_THRESHOLD) {
            return Optional.empty();
        }
        long tick = companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        String key = companion.getUuidAsString();
        long previous = this.lastWarningTick.getOrDefault(key, Long.MIN_VALUE);
        if (previous != Long.MIN_VALUE && tick - previous < WARNING_COOLDOWN_TICKS) {
            return Optional.empty();
        }
        this.lastWarningTick.put(key, tick);
        BlockPos pos = companion.getBlockPos();
        String tier = normalizedDouble >= CRITICAL_THREAT_THRESHOLD ? "critical" : "high";
        return Optional.of(
            WARNING_PREFIX
                + ":tier="
                + tier
                + ":threat="
                + normalizedThreat
                + ":x="
                + pos.getX()
                + ":y="
                + pos.getY()
                + ":z="
                + pos.getZ()
        );
    }

    public Optional<String> generateWarning(CompanionEntity companion, double threatScore) {
        if (companion == null || threatScore < HIGH_DANGER_THRESHOLD) {
            return Optional.empty();
        }
        long tick = companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        String key = companion.getUuidAsString();
        long previous = this.lastWarningTick.getOrDefault(key, Long.MIN_VALUE);
        if (previous != Long.MIN_VALUE && tick - previous < WARNING_COOLDOWN_TICKS) {
            return Optional.empty();
        }
        this.lastWarningTick.put(key, tick);
        BlockPos pos = companion.getBlockPos();
        String tier = threatScore >= CRITICAL_THREAT_THRESHOLD ? "critical" : "high";
        return Optional.of(
            WARNING_PREFIX
                + ":tier="
                + tier
                + ":threat="
                + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, Math.min(1.0D, threatScore)))
                + ":x="
                + pos.getX()
                + ":y="
                + pos.getY()
                + ":z="
                + pos.getZ()
        );
    }
}
