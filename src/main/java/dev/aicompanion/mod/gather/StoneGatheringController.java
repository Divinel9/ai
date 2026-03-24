package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class StoneGatheringController {
    static final int QUARRY_RADIUS = 8;
    static final int QUARRY_DEPTH = 16;
    static final int SCAN_RADIUS = 16;
    static final Set<String> STONE_TYPES = Set.of(
        "stone", "cobblestone", "deepslate", "cobbled_deepslate",
        "granite", "diorite", "andesite", "tuff", "calcite",
        "sandstone", "red_sandstone", "smooth_stone"
    );

    record StoneDeposit(BlockPos position, String stoneType, int estimatedBlocks) {}
    record QuarryPlan(BlockPos start, int width, int depth, String targetStone, int estimatedYield, String statusCode) {}

    QuarryPlan planQuarry(CompanionEntity companion, String targetStone) {
        try {
            if (companion == null) {
                return new QuarryPlan(BlockPos.ORIGIN, 0, 0, "", 0, "stone:error:null");
            }
            BlockPos start = companion.getBlockPos().down();
            String stone = targetStone != null ? targetStone.toLowerCase(Locale.ROOT) : "cobblestone";
            int estimatedYield = QUARRY_RADIUS * QUARRY_RADIUS * QUARRY_DEPTH;
            return new QuarryPlan(start, QUARRY_RADIUS, QUARRY_DEPTH, stone, estimatedYield, "stone:quarry:yield=" + estimatedYield);
        } catch (Exception e) {
            return new QuarryPlan(BlockPos.ORIGIN, 0, 0, "", 0, "stone:error:" + e.getMessage());
        }
    }

    List<StoneDeposit> scanForStone(ServerWorld world, BlockPos center, String targetType) {
        try {
            if (world == null || center == null) {
                return List.of();
            }
            List<StoneDeposit> deposits = new ArrayList<>();
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 4) {
                for (int dy = -SCAN_RADIUS; dy <= 2; dy += 4) {
                    for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 4) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        String type = classifyStone(state);
                        if (type != null && (targetType == null || type.equals(targetType.toLowerCase(Locale.ROOT)))) {
                            int count = estimateDeposit(world, pos, state);
                            deposits.add(new StoneDeposit(pos, type, count));
                        }
                    }
                }
            }
            return deposits;
        } catch (Exception e) {
            return List.of();
        }
    }

    boolean useSilkTouch(String stoneType) {
        try {
            if (stoneType == null) {
                return false;
            }
            String lower = stoneType.toLowerCase(Locale.ROOT);
            return "stone".equals(lower) || lower.contains("smooth");
        } catch (Exception e) {
            return false;
        }
    }

    String emitCode(QuarryPlan plan) {
        if (plan == null) {
            return "stone:none";
        }
        return plan.statusCode();
    }

    private String classifyStone(BlockState state) {
        if (state.isOf(Blocks.STONE)) return "stone";
        if (state.isOf(Blocks.COBBLESTONE)) return "cobblestone";
        if (state.isOf(Blocks.DEEPSLATE)) return "deepslate";
        if (state.isOf(Blocks.COBBLED_DEEPSLATE)) return "cobbled_deepslate";
        if (state.isOf(Blocks.GRANITE)) return "granite";
        if (state.isOf(Blocks.DIORITE)) return "diorite";
        if (state.isOf(Blocks.ANDESITE)) return "andesite";
        if (state.isOf(Blocks.TUFF)) return "tuff";
        if (state.isOf(Blocks.CALCITE)) return "calcite";
        return null;
    }

    private int estimateDeposit(ServerWorld world, BlockPos pos, BlockState targetState) {
        try {
            int count = 0;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (world.getBlockState(pos.add(dx, dy, dz)).isOf(targetState.getBlock())) {
                            count++;
                        }
                    }
                }
            }
            return count;
        } catch (Exception e) {
            return 1;
        }
    }
}
