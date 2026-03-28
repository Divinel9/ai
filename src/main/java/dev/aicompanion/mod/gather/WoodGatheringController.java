package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class WoodGatheringController {
    static final int SCAN_RADIUS = 24;
    static final int MAX_TREE_HEIGHT = 30;
    static final int REPLANT_DELAY_TICKS = 20;
    static final Set<String> TREE_SPECIES = Set.of(
        "oak", "birch", "spruce", "jungle", "acacia", "dark_oak", "mangrove", "cherry"
    );

    record TreeTarget(BlockPos base, String species, int estimatedLogs) {}
    record WoodPlan(List<TreeTarget> trees, int totalEstimatedLogs, String statusCode) {}

    WoodPlan planWoodGathering(CompanionEntity companion, String preferredSpecies) {
        try {
            if (companion == null) {
                return new WoodPlan(List.of(), 0, "wood:error:null");
            }
            if (!(companion.getWorld() instanceof ServerWorld world)) {
                return new WoodPlan(List.of(), 0, "wood:error:not_server");
            }
            BlockPos center = companion.getBlockPos();
            List<TreeTarget> trees = new ArrayList<>();
            int totalLogs = 0;
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 3) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 3) {
                    for (int dy = -2; dy <= 6; dy++) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        if (state.isIn(BlockTags.LOGS)) {
                            String species = identifySpecies(state);
                            if (preferredSpecies == null || preferredSpecies.isBlank() || species.contains(preferredSpecies.toLowerCase(Locale.ROOT))) {
                                int logs = estimateLogCount(world, pos);
                                trees.add(new TreeTarget(pos, species, logs));
                                totalLogs += logs;
                            }
                        }
                    }
                }
            }
            return new WoodPlan(trees, totalLogs, "wood:ok:trees=" + trees.size() + ":logs=" + totalLogs);
        } catch (Exception e) {
            return new WoodPlan(List.of(), 0, "wood:error:" + e.getMessage());
        }
    }

    boolean shouldReplant(CompanionEntity companion) {
        try {
            return companion != null;
        } catch (Exception e) {
            return false;
        }
    }

    boolean needsLeafClearing(ServerWorld world, BlockPos treeBase) {
        try {
            if (world == null || treeBase == null) {
                return false;
            }
            int leafCount = 0;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = 0; dy <= 8; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (world.getBlockState(treeBase.add(dx, dy, dz)).isIn(BlockTags.LEAVES)) {
                            leafCount++;
                        }
                    }
                }
            }
            return leafCount > 10;
        } catch (Exception e) {
            return false;
        }
    }

    String emitCode(WoodPlan plan) {
        if (plan == null) {
            return "wood:none";
        }
        return plan.statusCode();
    }

    private String identifySpecies(BlockState state) {
        try {
            if (state.isOf(Blocks.OAK_LOG)) return "oak";
            if (state.isOf(Blocks.BIRCH_LOG)) return "birch";
            if (state.isOf(Blocks.SPRUCE_LOG)) return "spruce";
            if (state.isOf(Blocks.JUNGLE_LOG)) return "jungle";
            if (state.isOf(Blocks.ACACIA_LOG)) return "acacia";
            if (state.isOf(Blocks.DARK_OAK_LOG)) return "dark_oak";
            if (state.isOf(Blocks.MANGROVE_LOG)) return "mangrove";
            if (state.isOf(Blocks.CHERRY_LOG)) return "cherry";
            return "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }

    private int estimateLogCount(ServerWorld world, BlockPos base) {
        try {
            int count = 0;
            for (int y = 0; y < MAX_TREE_HEIGHT; y++) {
                if (world.getBlockState(base.up(y)).isIn(BlockTags.LOGS)) {
                    count++;
                } else {
                    break;
                }
            }
            return Math.max(1, count);
        } catch (Exception e) {
            return 4;
        }
    }
}
