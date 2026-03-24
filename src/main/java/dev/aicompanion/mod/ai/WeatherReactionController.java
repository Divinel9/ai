package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.memory.MemoryEventType;

/**
 * 날씨 변화 반응. 비/폭풍 시작되면 status code 발행.
 */
public final class WeatherReactionController {
    private static final int REACTION_COOLDOWN = 1200;

    private boolean wasRaining;
    private boolean wasThundering;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        boolean raining = companion.getWorld().isRaining();
        boolean thundering = companion.getWorld().isThundering();

        if (thundering && !this.wasThundering) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("weather:thunder_start");
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION,
                "Weather changed to thunderstorm", 3, companion.getWorld().getTime(), companion.getBlockPos());
            this.cooldown = REACTION_COOLDOWN;
        } else if (raining && !this.wasRaining) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("weather:rain_start");
            this.cooldown = REACTION_COOLDOWN;
        } else if (!raining && this.wasRaining) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("weather:clear");
            this.cooldown = REACTION_COOLDOWN;
        }

        this.wasRaining = raining;
        this.wasThundering = thundering;
    }
}
