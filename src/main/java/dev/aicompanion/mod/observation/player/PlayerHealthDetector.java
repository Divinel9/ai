package dev.aicompanion.mod.observation.player;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PlayerHealthDetector {
    public static final float HEALTH_WARNING = 8.0f;
    public static final float HEALTH_CRITICAL = 4.0f;

    public Optional<String> detect(ServerPlayerEntity player) {
        if (player == null) {
            return Optional.empty();
        }
        float health = player.getHealth();
        if (health <= HEALTH_CRITICAL) {
            return Optional.of(emitCode("critical", health));
        }
        if (health <= HEALTH_WARNING) {
            return Optional.of(emitCode("low", health));
        }
        return Optional.empty();
    }

    public String emitCode(String level, float health) {
        String safeLevel = level == null || level.isBlank() ? "low" : level;
        return "observation:player_health_" + safeLevel + ":hp="
            + String.format(Locale.ROOT, "%.1f", Math.max(0.0f, health));
    }
}
