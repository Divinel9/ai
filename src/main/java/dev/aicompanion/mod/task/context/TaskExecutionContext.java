package dev.aicompanion.mod.task.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.ObservationManager;
import net.minecraft.server.world.ServerWorld;

public record TaskExecutionContext(
    ServerWorld world,
    CompanionEntity companion,
    ObservationManager observations,
    long currentTick
) {
    public boolean isFavorable(String taskType) {
        String normalizedTask = taskType == null ? "" : taskType.toLowerCase(java.util.Locale.ROOT);
        String weather = currentWeather();
        double health = currentHealth();
        if (normalizedTask.contains("build")) {
            return !"rain".equals(weather) && !"thunder".equals(weather) && health >= 10.0D;
        }
        if (normalizedTask.contains("mine")) {
            return health >= 8.0D;
        }
        if (normalizedTask.contains("farm")) {
            return !"thunder".equals(weather);
        }
        return health >= 6.0D;
    }

    public double getRiskLevel() {
        double weatherRisk = switch (currentWeather()) {
            case "thunder" -> 0.6D;
            case "rain" -> 0.2D;
            default -> 0.0D;
        };
        double health = currentHealth();
        double maxHealth = this.companion == null ? 20.0D : Math.max(1.0D, this.companion.getMaxHealth());
        double healthRisk = Math.max(0.0D, 1.0D - Math.min(1.0D, health / maxHealth));
        double observationRisk = this.observations == null ? 0.2D : 0.0D;
        return Math.max(0.0D, Math.min(1.0D, weatherRisk + (healthRisk * 0.5D) + observationRisk));
    }

    private String currentWeather() {
        if (this.world == null) {
            return "clear";
        }
        if (this.world.isThundering()) {
            return "thunder";
        }
        if (this.world.isRaining()) {
            return "rain";
        }
        return "clear";
    }

    private double currentHealth() {
        return this.companion == null ? 0.0D : Math.max(0.0D, this.companion.getHealth());
    }
}
