package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class MiningOreDetector {
    public OreScan scan(ServerWorld world, BlockPos center, String query, int radius) {
        if (world == null || center == null) {
            return new OreScan(0, 0, null, "gather:mining:ore:matches=0:exposed=0:nearest=-:query=none");
        }
        String normalizedQuery = normalize(query);
        int safeRadius = Math.max(1, radius);
        int matches = 0;
        int exposed = 0;
        BlockPos nearest = null;
        int nearestDistance = Integer.MAX_VALUE;
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dy = -safeRadius; dy <= safeRadius; dy++) {
                for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                    BlockPos samplePos = center.add(dx, dy, dz);
                    BlockState sampleState = world.getBlockState(samplePos);
                    if (!matches(sampleState, normalizedQuery)) {
                        continue;
                    }
                    matches++;
                    if (isExposed(world, samplePos)) {
                        exposed++;
                    }
                    int distance = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        nearest = samplePos.toImmutable();
                    }
                }
            }
        }
        String statusCode = "gather:mining:ore:matches=" + matches
            + ":exposed=" + exposed
            + ":nearest=" + formatPos(nearest)
            + ":query=" + (normalizedQuery.isBlank() ? "none" : normalizedQuery);
        return new OreScan(matches, exposed, nearest, statusCode);
    }

    private boolean matches(BlockState state, String query) {
        if (state == null || state.isAir()) {
            return false;
        }
        String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
        if (query.isBlank()) {
            return blockId.contains("ore") || blockId.contains("debris");
        }
        return switch (query) {
            case "diamond" -> blockId.contains("diamond_ore");
            case "netherite" -> blockId.contains("ancient_debris");
            case "redstone" -> blockId.contains("redstone_ore");
            case "iron" -> blockId.contains("iron_ore");
            case "gold" -> blockId.contains("gold_ore");
            case "coal" -> blockId.contains("coal_ore");
            case "lapis" -> blockId.contains("lapis_ore");
            case "emerald" -> blockId.contains("emerald_ore");
            case "copper" -> blockId.contains("copper_ore");
            case "quartz" -> blockId.contains("quartz_ore");
            case "ore" -> blockId.contains("ore") || blockId.contains("debris");
            default -> blockId.contains(query);
        };
    }

    private boolean isExposed(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos.north()).isAir()
            || world.getBlockState(pos.south()).isAir()
            || world.getBlockState(pos.east()).isAir()
            || world.getBlockState(pos.west()).isAir()
            || world.getBlockState(pos.up()).isAir()
            || world.getBlockState(pos.down()).isAir();
    }

    private String normalize(String query) {
        String normalized = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        if (normalized.contains("ancient_debris")) {
            return "netherite";
        }
        if (normalized.contains("ore")) {
            return normalized;
        }
        if (normalized.contains("diamond")) {
            return "diamond";
        }
        if (normalized.contains("netherite")) {
            return "netherite";
        }
        if (normalized.contains("redstone")) {
            return "redstone";
        }
        if (normalized.contains("iron")) {
            return "iron";
        }
        if (normalized.contains("gold")) {
            return "gold";
        }
        if (normalized.contains("coal")) {
            return "coal";
        }
        if (normalized.contains("lapis")) {
            return "lapis";
        }
        if (normalized.contains("emerald")) {
            return "emerald";
        }
        if (normalized.contains("copper")) {
            return "copper";
        }
        if (normalized.contains("quartz")) {
            return "quartz";
        }
        return normalized;
    }

    private static String formatPos(BlockPos pos) {
        if (pos == null) {
            return "-";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public record OreScan(int matches, int exposedMatches, BlockPos nearest, String statusCode) {
        public OreScan {
            matches = Math.max(0, matches);
            exposedMatches = Math.max(0, exposedMatches);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:ore:matches=0:exposed=0:nearest=-:query=none"
                : statusCode;
        }
    }
}
