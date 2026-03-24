package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class AutoDeathLocationMemory {
    public static final int DEATH_MEMORY_MAX = 10;
    private final List<DeathRecord> records = new ArrayList<>();

    public void recordDeath(BlockPos deathPos, String cause, long gameTick) {
        if (deathPos == null) {
            return;
        }
        records.add(new DeathRecord(deathPos.toImmutable(), normalizeCause(cause), Math.max(0L, gameTick)));
        while (records.size() > DEATH_MEMORY_MAX) {
            records.removeFirst();
        }
    }

    public List<DeathRecord> getDeathLocations() {
        return List.copyOf(records);
    }

    private static String normalizeCause(String cause) {
        return cause == null ? "unknown" : cause.trim().toLowerCase(Locale.ROOT);
    }

    public record DeathRecord(BlockPos deathPos, String cause, long gameTick) {
        public DeathRecord {
            deathPos = deathPos == null ? BlockPos.ORIGIN : deathPos.toImmutable();
            cause = cause == null || cause.isBlank() ? "unknown" : cause;
            gameTick = Math.max(0L, gameTick);
        }
    }
}
