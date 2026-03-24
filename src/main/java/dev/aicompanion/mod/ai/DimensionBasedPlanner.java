package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.world.World;

import java.util.List;

/**
 * Adjust plans based on dimension.
 * Nether = find fortress. End = find cities. Overworld = normal.
 */
public final class DimensionBasedPlanner {

    private static final int PLAN_INTERVAL = 400;

    private int cooldown;
    private DimensionType currentDimension = DimensionType.OVERWORLD;
    private String currentPlan = "normal";

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }
            this.cooldown = PLAN_INTERVAL;

            DimensionType dim = detectDimension(companion);
            if (dim != this.currentDimension) {
                this.currentDimension = dim;
                this.currentPlan = planForDimension(dim);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "dim_plan:" + dim.name().toLowerCase() + ":" + this.currentPlan);
            }
        } catch (Exception e) {
            this.cooldown = PLAN_INTERVAL;
        }
    }

    public String evaluate(CompanionEntity companion) {
        try {
            this.currentDimension = detectDimension(companion);
            this.currentPlan = planForDimension(this.currentDimension);

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "dim_plan:" + this.currentDimension.name().toLowerCase() + ":" + this.currentPlan);
            return "dim_plan:" + this.currentPlan;
        } catch (Exception e) {
            return "dim_plan:error";
        }
    }

    private DimensionType detectDimension(CompanionEntity companion) {
        try {
            var dimensionKey = companion.getWorld().getRegistryKey();
            if (dimensionKey == World.NETHER) {
                return DimensionType.NETHER;
            }
            if (dimensionKey == World.END) {
                return DimensionType.END;
            }
            return DimensionType.OVERWORLD;
        } catch (Exception e) {
            return DimensionType.OVERWORLD;
        }
    }

    private String planForDimension(DimensionType dim) {
        return switch (dim) {
            case OVERWORLD -> "normal";
            case NETHER -> "nether_survival";
            case END -> "end_exploration";
        };
    }

    public List<String> getSuggestedActivities() {
        return switch (this.currentDimension) {
            case OVERWORLD -> List.of("gather", "build", "farm", "explore", "trade");
            case NETHER -> List.of("find_fortress", "gather_blaze_rods", "mine_quartz",
                "avoid_lava", "find_bastion", "gather_glowstone");
            case END -> List.of("find_end_city", "gather_chorus_fruit", "find_elytra",
                "avoid_void", "defeat_dragon", "explore_islands");
        };
    }

    public List<String> getDangerWarnings() {
        return switch (this.currentDimension) {
            case OVERWORLD -> List.of();
            case NETHER -> List.of("lava_everywhere", "ghast_fireballs", "no_water",
                "piglin_aggro", "terrain_unstable");
            case END -> List.of("void_below", "enderman_swarms", "dragon_attack",
                "no_natural_resources", "long_falls");
        };
    }

    public boolean isHostileDimension() {
        return this.currentDimension != DimensionType.OVERWORLD;
    }

    public DimensionType getCurrentDimension() {
        return this.currentDimension;
    }

    public String getCurrentPlan() {
        return this.currentPlan;
    }

    public double getDangerMultiplier() {
        return switch (this.currentDimension) {
            case OVERWORLD -> 1.0;
            case NETHER -> 1.8;
            case END -> 2.0;
        };
    }

    public enum DimensionType {
        OVERWORLD,
        NETHER,
        END
    }
}
