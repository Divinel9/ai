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

public final class NetherResourceCollector {
    static final int SCAN_RADIUS = 16;
    static final int ANCIENT_DEBRIS_Y_MIN = 8;
    static final int ANCIENT_DEBRIS_Y_MAX = 22;
    static final int QUARTZ_OPTIMAL_Y = 15;
    static final int GLOWSTONE_OPTIMAL_Y = 100;
    static final double LAVA_DANGER_RADIUS = 4.0D;
    static final Map<String, Double> NETHER_RESOURCE_RISK = Map.of(
        "ancient_debris", 0.8D,
        "nether_quartz", 0.4D,
        "glowstone", 0.5D,
        "soul_sand", 0.3D,
        "nether_gold_ore", 0.6D,
        "crying_obsidian", 0.4D,
        "blackstone", 0.3D
    );

    record NetherTarget(BlockPos position, String resource, int estimatedCount, double risk) {}
    record NetherPlan(List<NetherTarget> targets, boolean isInNether, String statusCode) {}

    NetherPlan planCollection(CompanionEntity companion, String targetResource) {
        try {
            if (companion == null) {
                return new NetherPlan(List.of(), false, "nether:error:null");
            }
            boolean inNether = companion.getWorld().getRegistryKey() == World.NETHER;
            if (!inNether) {
                return new NetherPlan(List.of(), false, "nether:error:wrong_dimension");
            }
            ServerWorld world = (ServerWorld) companion.getWorld();
            BlockPos center = companion.getBlockPos();
            String target = targetResource != null ? targetResource.toLowerCase(Locale.ROOT) : "nether_quartz";
            List<NetherTarget> targets = scanNether(world, center, target);
            return new NetherPlan(targets, true, "nether:ok:found=" + targets.size());
        } catch (Exception e) {
            return new NetherPlan(List.of(), false, "nether:error:" + e.getMessage());
        }
    }

    boolean isNetherResource(String resource) {
        if (resource == null) return false;
        return NETHER_RESOURCE_RISK.containsKey(resource.toLowerCase(Locale.ROOT));
    }

    double assessRisk(String resource) {
        if (resource == null) return 0.5D;
        return NETHER_RESOURCE_RISK.getOrDefault(resource.toLowerCase(Locale.ROOT), 0.5D);
    }

    boolean isNearLava(ServerWorld world, BlockPos pos) {
        try {
            if (world == null || pos == null) return false;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (world.getBlockState(pos.add(dx, dy, dz)).isOf(Blocks.LAVA)) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    String emitCode(NetherPlan plan) {
        if (plan == null) return "nether:none";
        return plan.statusCode();
    }

    private List<NetherTarget> scanNether(ServerWorld world, BlockPos center, String target) {
        List<NetherTarget> targets = new ArrayList<>();
        try {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 3) {
                for (int dy = -SCAN_RADIUS; dy <= SCAN_RADIUS; dy += 3) {
                    for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 3) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        if (matchesNetherResource(state, target)) {
                            double risk = NETHER_RESOURCE_RISK.getOrDefault(target, 0.5D);
                            if (isNearLava(world, pos)) {
                                risk = Math.min(1.0D, risk + 0.3D);
                            }
                            targets.add(new NetherTarget(pos, target, 1, risk));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[NetherResourceCollector] Swallowed exception", ignored);
        }
        return targets;
    }

    private boolean matchesNetherResource(BlockState state, String resource) {
        return switch (resource) {
            case "ancient_debris" -> state.isOf(Blocks.ANCIENT_DEBRIS);
            case "nether_quartz", "quartz" -> state.isOf(Blocks.NETHER_QUARTZ_ORE);
            case "glowstone" -> state.isOf(Blocks.GLOWSTONE);
            case "soul_sand" -> state.isOf(Blocks.SOUL_SAND);
            case "nether_gold_ore" -> state.isOf(Blocks.NETHER_GOLD_ORE);
            case "crying_obsidian" -> state.isOf(Blocks.CRYING_OBSIDIAN);
            case "blackstone" -> state.isOf(Blocks.BLACKSTONE);
            default -> false;
        };
    }
}
