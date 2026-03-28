package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Biome temperature awareness: suggest water/shade in deserts, shelter/warmth in snow,
 * comment on temperature changes, adjust behavior in extreme temps.
 */
public final class TemperatureAwareness {
    private static final int CHECK_INTERVAL = 300;
    private static final float HOT_THRESHOLD = 1.5F;
    private static final float COLD_THRESHOLD = 0.15F;

    private int cooldown;
    private String lastTemperatureZone = "normal";

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = CHECK_INTERVAL;

            if (companion.getWorld().isClient()) return;

            RegistryEntry<Biome> biomeEntry = companion.getWorld().getBiome(companion.getBlockPos());
            float temperature = biomeEntry.value().getTemperature();
            String zone = categorize(temperature);

            if (!zone.equals(this.lastTemperatureZone)) {
                switch (zone) {
                    case "hot" -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "environment:hot_biome:suggest_water_shade:temp=" + temperature);
                    case "cold" -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "environment:cold_biome:suggest_shelter_warmth:temp=" + temperature);
                    case "normal" -> companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "environment:comfortable_temperature:temp=" + temperature);
                }
            }

            this.lastTemperatureZone = zone;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[TemperatureAwareness] Swallowed exception", e); // Silently recover
        }
    }

    private String categorize(float temperature) {
        if (temperature >= HOT_THRESHOLD) return "hot";
        if (temperature <= COLD_THRESHOLD) return "cold";
        return "normal";
    }

    public String getCurrentTemperatureZone() {
        return this.lastTemperatureZone;
    }

    public boolean isExtremeTemperature() {
        return "hot".equals(this.lastTemperatureZone) || "cold".equals(this.lastTemperatureZone);
    }
}
