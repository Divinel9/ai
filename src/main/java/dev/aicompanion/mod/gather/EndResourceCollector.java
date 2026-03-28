package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import dev.aicompanion.mod.AiCompanionMod;

public final class EndResourceCollector {
    static final int SCAN_RADIUS = 16;
    static final double VOID_DANGER_Y = 0.0D;
    static final int CHORUS_SCAN_RADIUS = 24;
    static final Map<String, Double> END_RESOURCE_RISK = Map.of(
        "end_stone", 0.3D,
        "chorus_fruit", 0.4D,
        "shulker_shell", 0.7D,
        "elytra", 0.9D,
        "purpur_block", 0.5D,
        "end_rod", 0.3D,
        "dragon_breath", 0.95D
    );

    record EndTarget(BlockPos position, String resource, int estimatedCount, double risk) {}
    record EndPlan(List<EndTarget> targets, boolean isInEnd, String statusCode) {}

    EndPlan planCollection(CompanionEntity companion, String targetResource) {
        try {
            if (companion == null) {
                return new EndPlan(List.of(), false, "end:error:null");
            }
            boolean inEnd = companion.getWorld().getRegistryKey() == World.END;
            if (!inEnd) {
                return new EndPlan(List.of(), false, "end:error:wrong_dimension");
            }
            ServerWorld world = (ServerWorld) companion.getWorld();
            BlockPos center = companion.getBlockPos();
            String target = targetResource != null ? targetResource.toLowerCase(Locale.ROOT) : "end_stone";
            List<EndTarget> targets = scanEnd(world, center, target);
            return new EndPlan(targets, true, "end:ok:found=" + targets.size());
        } catch (Exception e) {
            return new EndPlan(List.of(), false, "end:error:" + e.getMessage());
        }
    }

    boolean isEndResource(String resource) {
        if (resource == null) return false;
        return END_RESOURCE_RISK.containsKey(resource.toLowerCase(Locale.ROOT));
    }

    boolean isNearVoid(BlockPos pos) {
        try {
            return pos != null && pos.getY() < VOID_DANGER_Y + 5;
        } catch (Exception e) {
            return false;
        }
    }

    double assessRisk(String resource, BlockPos position) {
        try {
            double baseRisk = END_RESOURCE_RISK.getOrDefault(
                resource != null ? resource.toLowerCase(Locale.ROOT) : "", 0.5D);
            if (isNearVoid(position)) {
                baseRisk = Math.min(1.0D, baseRisk + 0.3D);
            }
            return baseRisk;
        } catch (Exception e) {
            return 0.5D;
        }
    }

    String emitCode(EndPlan plan) {
        if (plan == null) return "end:none";
        return plan.statusCode();
    }

    private List<EndTarget> scanEnd(ServerWorld world, BlockPos center, String target) {
        List<EndTarget> targets = new ArrayList<>();
        try {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 3) {
                for (int dy = -SCAN_RADIUS; dy <= SCAN_RADIUS; dy += 3) {
                    for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 3) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        if (matchesEndResource(state, target)) {
                            double risk = assessRisk(target, pos);
                            targets.add(new EndTarget(pos, target, 1, risk));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[EndResourceCollector] Swallowed exception", ignored);
        }
        return targets;
    }

    private boolean matchesEndResource(BlockState state, String resource) {
        return switch (resource) {
            case "end_stone" -> state.isOf(Blocks.END_STONE);
            case "chorus_fruit", "chorus_plant" -> state.isOf(Blocks.CHORUS_PLANT) || state.isOf(Blocks.CHORUS_FLOWER);
            case "purpur_block" -> state.isOf(Blocks.PURPUR_BLOCK);
            case "end_rod" -> state.isOf(Blocks.END_ROD);
            default -> false;
        };
    }
}
