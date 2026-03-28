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

public final class BulkResourceCollector {
    static final int SCAN_RADIUS = 24;
    static final int BULK_THRESHOLD = 64;
    static final int MAX_BULK_TARGETS = 128;
    static final Set<String> BULK_RESOURCES = Set.of(
        "cobblestone", "dirt", "sand", "gravel", "netherrack",
        "stone", "deepslate", "granite", "diorite", "andesite", "tuff"
    );
    static final Map<String, Integer> STACKS_PER_PROJECT = Map.of(
        "small_house", 4,
        "medium_house", 16,
        "large_house", 32,
        "wall", 8,
        "bridge", 12,
        "tower", 20
    );

    record BulkTarget(BlockPos position, String resource, int estimatedCount) {}
    record BulkPlan(List<BulkTarget> targets, int totalEstimated, String statusCode) {}

    BulkPlan planBulkCollection(CompanionEntity companion, String resource, int needed) {
        try {
            if (companion == null || resource == null || needed <= 0) {
                return new BulkPlan(List.of(), 0, "bulk:error:input");
            }
            if (!(companion.getWorld() instanceof ServerWorld world)) {
                return new BulkPlan(List.of(), 0, "bulk:error:not_server");
            }
            BlockPos center = companion.getBlockPos();
            List<BulkTarget> targets = scanBulk(world, center, resource.toLowerCase(Locale.ROOT));
            int total = 0;
            for (BulkTarget t : targets) {
                total += t.estimatedCount();
            }
            return new BulkPlan(targets, total, "bulk:ok:found=" + total + ":needed=" + needed);
        } catch (Exception e) {
            return new BulkPlan(List.of(), 0, "bulk:error:" + e.getMessage());
        }
    }

    int estimateForProject(String projectType) {
        try {
            if (projectType == null) {
                return 0;
            }
            return STACKS_PER_PROJECT.getOrDefault(projectType.toLowerCase(Locale.ROOT), 8) * 64;
        } catch (Exception e) {
            return 0;
        }
    }

    boolean isBulkResource(String resource) {
        if (resource == null) {
            return false;
        }
        return BULK_RESOURCES.contains(resource.toLowerCase(Locale.ROOT));
    }

    String emitCode(BulkPlan plan) {
        if (plan == null) {
            return "bulk:none";
        }
        return plan.statusCode();
    }

    private List<BulkTarget> scanBulk(ServerWorld world, BlockPos center, String resource) {
        List<BulkTarget> targets = new ArrayList<>();
        try {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 4) {
                for (int dy = -SCAN_RADIUS; dy <= 4; dy += 4) {
                    for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 4) {
                        if (targets.size() >= MAX_BULK_TARGETS) {
                            return targets;
                        }
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        if (matchesBulkResource(state, resource)) {
                            int count = countCluster(world, pos, state);
                            targets.add(new BulkTarget(pos, resource, count));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[BulkResourceCollector] Swallowed exception", ignored);
        }
        return targets;
    }

    private boolean matchesBulkResource(BlockState state, String resource) {
        return switch (resource) {
            case "cobblestone" -> state.isOf(Blocks.COBBLESTONE);
            case "dirt" -> state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK);
            case "sand" -> state.isOf(Blocks.SAND);
            case "gravel" -> state.isOf(Blocks.GRAVEL);
            case "netherrack" -> state.isOf(Blocks.NETHERRACK);
            case "stone" -> state.isOf(Blocks.STONE);
            case "deepslate" -> state.isOf(Blocks.DEEPSLATE);
            case "granite" -> state.isOf(Blocks.GRANITE);
            case "diorite" -> state.isOf(Blocks.DIORITE);
            case "andesite" -> state.isOf(Blocks.ANDESITE);
            case "tuff" -> state.isOf(Blocks.TUFF);
            default -> false;
        };
    }

    private int countCluster(ServerWorld world, BlockPos pos, BlockState target) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (world.getBlockState(pos.add(dx, dy, dz)).isOf(target.getBlock())) {
                        count++;
                    }
                }
            }
        }
        return count;
    }
}
