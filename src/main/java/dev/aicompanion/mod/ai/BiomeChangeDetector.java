package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;

public final class BiomeChangeDetector {
    private static final int COOLDOWN_TICKS = 200;
    private int cooldown;
    private String lastBiome = "";

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        RegistryEntry<Biome> entry = companion.getWorld().getBiome(companion.getBlockPos());
        String biome = entry.getKey().map(k -> k.getValue().getPath()).orElse("unknown");
        if (!biome.equals(this.lastBiome) && !this.lastBiome.isEmpty()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "biome:entered:" + biome);
            this.cooldown = COOLDOWN_TICKS;
        }
        this.lastBiome = biome;
    }
}
