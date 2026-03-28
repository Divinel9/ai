package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class OreGatheringController {
    static final int VEIN_SCAN_RADIUS = 4;
    static final int SCAN_RADIUS = 16;
    static final int DIAMOND_OPTIMAL_Y = -59;
    static final int IRON_OPTIMAL_Y = 16;
    static final int GOLD_OPTIMAL_Y = -16;
    static final int COPPER_OPTIMAL_Y = 48;
    static final int COAL_OPTIMAL_Y = 96;
    static final int LAPIS_OPTIMAL_Y = -1;
    static final int REDSTONE_OPTIMAL_Y = -59;
    static final int EMERALD_OPTIMAL_Y = 232;
    static final Map<String, Integer> OPTIMAL_Y_LEVELS = Map.ofEntries(
        Map.entry("diamond", DIAMOND_OPTIMAL_Y),
        Map.entry("iron", IRON_OPTIMAL_Y),
        Map.entry("gold", GOLD_OPTIMAL_Y),
        Map.entry("copper", COPPER_OPTIMAL_Y),
        Map.entry("coal", COAL_OPTIMAL_Y),
        Map.entry("lapis", LAPIS_OPTIMAL_Y),
        Map.entry("redstone", REDSTONE_OPTIMAL_Y),
        Map.entry("emerald", EMERALD_OPTIMAL_Y)
    );

    record OreVein(BlockPos start, String oreType, int estimatedBlocks, int yLevel) {}
    record OrePlan(List<OreVein> veins, int optimalY, boolean useFortune, boolean useSilkTouch, String statusCode) {}

    OrePlan planOreGathering(CompanionEntity companion, String targetOre) {
        try {
            if (companion == null || targetOre == null) {
                return new OrePlan(List.of(), 0, false, false, "ore:error:null");
            }
            String lower = targetOre.toLowerCase(Locale.ROOT);
            int optimalY = OPTIMAL_Y_LEVELS.getOrDefault(lower, 0);
            boolean fortune = shouldUseFortune(lower);
            boolean silkTouch = shouldUseSilkTouch(lower);
            if (!(companion.getWorld() instanceof ServerWorld world)) {
                return new OrePlan(List.of(), 0, false, false, "ore:error:not_server");
            }
            List<OreVein> veins = scanForOre(world, companion.getBlockPos(), lower);
            veins.sort(Comparator.comparingInt(OreVein::estimatedBlocks).reversed());
            return new OrePlan(veins, optimalY, fortune, silkTouch, "ore:ok:veins=" + veins.size() + ":y=" + optimalY);
        } catch (Exception e) {
            return new OrePlan(List.of(), 0, false, false, "ore:error:" + e.getMessage());
        }
    }

    int followVein(ServerWorld world, BlockPos start) {
        try {
            if (world == null || start == null) {
                return 0;
            }
            BlockState startState = world.getBlockState(start);
            int count = 0;
            for (int dx = -VEIN_SCAN_RADIUS; dx <= VEIN_SCAN_RADIUS; dx++) {
                for (int dy = -VEIN_SCAN_RADIUS; dy <= VEIN_SCAN_RADIUS; dy++) {
                    for (int dz = -VEIN_SCAN_RADIUS; dz <= VEIN_SCAN_RADIUS; dz++) {
                        if (world.getBlockState(start.add(dx, dy, dz)).isOf(startState.getBlock())) {
                            count++;
                        }
                    }
                }
            }
            return count;
        } catch (Exception e) {
            return 0;
        }
    }

    boolean shouldUseFortune(String oreType) {
        if (oreType == null) return false;
        String lower = oreType.toLowerCase(Locale.ROOT);
        return "diamond".equals(lower) || "emerald".equals(lower) || "lapis".equals(lower)
            || "redstone".equals(lower) || "coal".equals(lower) || "copper".equals(lower);
    }

    boolean shouldUseSilkTouch(String oreType) {
        if (oreType == null) return false;
        String lower = oreType.toLowerCase(Locale.ROOT);
        return "diamond".equals(lower);
    }

    String emitCode(OrePlan plan) {
        if (plan == null) {
            return "ore:none";
        }
        return plan.statusCode();
    }

    private List<OreVein> scanForOre(ServerWorld world, BlockPos center, String oreType) {
        List<OreVein> veins = new ArrayList<>();
        try {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 4) {
                for (int dy = -SCAN_RADIUS; dy <= SCAN_RADIUS; dy += 4) {
                    for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 4) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        if (isTargetOre(state, oreType)) {
                            int veinSize = followVein(world, pos);
                            veins.add(new OreVein(pos, oreType, veinSize, pos.getY()));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[OreGatheringController] Swallowed exception", ignored);
        }
        return veins;
    }

    private boolean isTargetOre(BlockState state, String oreType) {
        return switch (oreType) {
            case "diamond" -> state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE);
            case "iron" -> state.isOf(Blocks.IRON_ORE) || state.isOf(Blocks.DEEPSLATE_IRON_ORE);
            case "gold" -> state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE);
            case "copper" -> state.isOf(Blocks.COPPER_ORE) || state.isOf(Blocks.DEEPSLATE_COPPER_ORE);
            case "coal" -> state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE);
            case "lapis" -> state.isOf(Blocks.LAPIS_ORE) || state.isOf(Blocks.DEEPSLATE_LAPIS_ORE);
            case "redstone" -> state.isOf(Blocks.REDSTONE_ORE) || state.isOf(Blocks.DEEPSLATE_REDSTONE_ORE);
            case "emerald" -> state.isOf(Blocks.EMERALD_ORE) || state.isOf(Blocks.DEEPSLATE_EMERALD_ORE);
            default -> false;
        };
    }
}
