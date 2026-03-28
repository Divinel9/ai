package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import net.minecraft.world.World;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Dimension-specific behavior: Nether (ghasts, lava), End (void, endermen),
 * Overworld (normal). Status codes for each dimension.
 */
public final class DimensionAwareness {
    private static final int CHECK_INTERVAL = 200;
    private static final int VOID_Y_THRESHOLD = 5;

    private int cooldown;
    private String currentDimension = "overworld";
    private boolean portalTracked;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = CHECK_INTERVAL;

            String dimension = detectDimension(companion);

            if (!dimension.equals(this.currentDimension)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "dimension:transition:" + this.currentDimension + "_to_" + dimension);
                companion.getMemorySystem().record(MemoryEventType.OBSERVATION,
                    "Entered " + dimension, 4, companion.getWorld().getTime(), companion.getBlockPos());
                companion.getMemorySystem().rememberPointOfInterest(
                    "portal", dimension + "_portal", companion.getBlockPos(), companion.getWorld().getTime());
                this.currentDimension = dimension;
            }

            switch (dimension) {
                case "nether" -> tickNether(companion);
                case "end" -> tickEnd(companion);
                default -> { /* overworld: normal behavior */ }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DimensionAwareness] Swallowed exception", e); // Silently recover
        }
    }

    private void tickNether(CompanionEntity companion) {
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap != null && snap.nearbyHazardBlocks() > 3) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("alert:nether:lava_danger");
        }
        if (snap != null && snap.nearbyHostileCount() > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("alert:nether:ghast_watch");
        }
    }

    private void tickEnd(CompanionEntity companion) {
        if (companion.getBlockY() < VOID_Y_THRESHOLD) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("alert:end:void_danger:y=" + companion.getBlockY());
        }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap != null && snap.nearbyHostileCount() > 2) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("alert:end:enderman_swarm");
        }
    }

    private String detectDimension(CompanionEntity companion) {
        if (companion.getWorld().getRegistryKey() == World.NETHER) return "nether";
        if (companion.getWorld().getRegistryKey() == World.END) return "end";
        return "overworld";
    }

    public String getCurrentDimension() {
        return this.currentDimension;
    }
}
