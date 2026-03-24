package dev.aicompanion.mod.observation.player;

import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PlayerHungerDetector {
    public static final int HUNGER_WARNING = 6;
    public static final int HUNGER_CRITICAL = 2;

    public Optional<String> detect(ServerPlayerEntity player) {
        if (player == null) {
            return Optional.empty();
        }
        int hunger = player.getHungerManager().getFoodLevel();
        if (hunger <= HUNGER_CRITICAL) {
            return Optional.of("observation:player_hunger_critical:level=" + hunger);
        }
        if (hunger <= HUNGER_WARNING) {
            return Optional.of("observation:player_hunger:level=" + hunger);
        }
        return Optional.empty();
    }
}
