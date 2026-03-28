package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class OceanResourceCollector {
    static final int SCAN_RADIUS = 16;
    static final int WATER_DEPTH_DANGER = 20;
    static final Set<String> OCEAN_RESOURCES = Set.of(
        "kelp", "sea_pickle", "prismarine", "prismarine_bricks", "dark_prismarine",
        "sea_lantern", "sponge", "coral", "tube_coral_block", "brain_coral_block",
        "bubble_coral_block", "fire_coral_block", "horn_coral_block"
    );
    static final Map<String, Double> OCEAN_RESOURCE_RISK = Map.of(
        "kelp", 0.2D,
        "sea_pickle", 0.2D,
        "prismarine", 0.6D,
        "sea_lantern", 0.6D,
        "sponge", 0.7D,
        "coral", 0.3D
    );

    record OceanTarget(BlockPos position, String resource, int estimatedCount, double risk, int waterDepth) {}
    record OceanPlan(List<OceanTarget> targets, boolean needsWaterBreathing, String statusCode) {}

    OceanPlan planCollection(CompanionEntity companion, String targetResource) {
        try {
            if (companion == null) {
                return new OceanPlan(List.of(), false, "ocean:error:null");
            }
            if (!(companion.getWorld() instanceof ServerWorld world)) {
                return new OceanPlan(List.of(), false, "ocean:error:not_server");
            }
            BlockPos center = companion.getBlockPos();
            String target = targetResource != null ? targetResource.toLowerCase(Locale.ROOT) : "kelp";
            List<OceanTarget> targets = scanOcean(world, center, target);
            boolean needsBreathing = targets.stream().anyMatch(t -> t.waterDepth() > 10);
            return new OceanPlan(targets, needsBreathing, "ocean:ok:found=" + targets.size());
        } catch (Exception e) {
            return new OceanPlan(List.of(), false, "ocean:error:" + e.getMessage());
        }
    }

    boolean isOceanResource(String resource) {
        if (resource == null) return false;
        return OCEAN_RESOURCES.contains(resource.toLowerCase(Locale.ROOT));
    }

    int measureWaterDepth(ServerWorld world, BlockPos surface) {
        try {
            if (world == null || surface == null) return 0;
            int depth = 0;
            BlockPos pos = surface;
            while (depth < 64 && world.getBlockState(pos).isOf(Blocks.WATER)) {
                depth++;
                pos = pos.down();
            }
            return depth;
        } catch (Exception e) {
            return 0;
        }
    }

    boolean needsWaterBreathing(int depth) {
        return depth > 10;
    }

    String emitCode(OceanPlan plan) {
        if (plan == null) return "ocean:none";
        return plan.statusCode();
    }

    private List<OceanTarget> scanOcean(ServerWorld world, BlockPos center, String target) {
        List<OceanTarget> targets = new ArrayList<>();
        try {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 3) {
                for (int dy = -SCAN_RADIUS; dy <= 4; dy += 3) {
                    for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 3) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        if (matchesOceanResource(state, target)) {
                            int depth = measureWaterDepth(world, pos);
                            double risk = OCEAN_RESOURCE_RISK.getOrDefault(target, 0.4D);
                            if (depth > WATER_DEPTH_DANGER) {
                                risk = Math.min(1.0D, risk + 0.3D);
                            }
                            targets.add(new OceanTarget(pos, target, 1, risk, depth));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[OceanResourceCollector] Swallowed exception", ignored);
        }
        return targets;
    }

    private boolean matchesOceanResource(BlockState state, String resource) {
        return switch (resource) {
            case "kelp" -> state.isOf(Blocks.KELP) || state.isOf(Blocks.KELP_PLANT);
            case "sea_pickle" -> state.isOf(Blocks.SEA_PICKLE);
            case "prismarine" -> state.isOf(Blocks.PRISMARINE);
            case "prismarine_bricks" -> state.isOf(Blocks.PRISMARINE_BRICKS);
            case "dark_prismarine" -> state.isOf(Blocks.DARK_PRISMARINE);
            case "sea_lantern" -> state.isOf(Blocks.SEA_LANTERN);
            case "sponge" -> state.isOf(Blocks.SPONGE) || state.isOf(Blocks.WET_SPONGE);
            case "tube_coral_block" -> state.isOf(Blocks.TUBE_CORAL_BLOCK);
            case "brain_coral_block" -> state.isOf(Blocks.BRAIN_CORAL_BLOCK);
            case "bubble_coral_block" -> state.isOf(Blocks.BUBBLE_CORAL_BLOCK);
            case "fire_coral_block" -> state.isOf(Blocks.FIRE_CORAL_BLOCK);
            case "horn_coral_block" -> state.isOf(Blocks.HORN_CORAL_BLOCK);
            default -> false;
        };
    }
}
