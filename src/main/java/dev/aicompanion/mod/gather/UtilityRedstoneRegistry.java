package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilityRedstoneRegistry {
    static final int REDSTONE_SCAN_RADIUS = 16;

    String deviceType(BlockState state) {
        if (state == null) {
            return "unknown";
        }
        if (state.isOf(Blocks.LEVER)) {
            return "lever";
        }
        if (state.isOf(Blocks.DISPENSER)) {
            return "dispenser";
        }
        if (state.isOf(Blocks.DROPPER)) {
            return "dropper";
        }
        if (state.isOf(Blocks.HOPPER)) {
            return "hopper";
        }
        if (state.isOf(Blocks.PISTON) || state.isOf(Blocks.STICKY_PISTON)) {
            return "piston";
        }
        if (state.isOf(Blocks.REDSTONE_LAMP) || state.isOf(Blocks.REDSTONE_TORCH)) {
            return "redstone_light";
        }
        String key = state.getBlock().getTranslationKey();
        return key == null || key.isBlank() ? "unknown" : key.toLowerCase(Locale.ROOT);
    }

    String emitCode(String deviceType, BlockPos pos) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        String normalizedType = normalize(deviceType);
        return "utility:redstone:type=" + normalizedType + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ();
    }

    String emitCode(String deviceType, BlockPos pos, String context, int failureCount) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        String normalizedType = normalize(deviceType);
        String normalizedContext = normalize(context);
        return "utility:redstone:type=" + normalizedType
            + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + registryMode(normalizedType, normalizedContext)
            + ":focus=" + registryFocus(normalizedType, normalizedContext);
    }

    String detectRedstoneComponents(BlockPos center, int radius, ServerWorld world) {
        if (world == null) {
            return "utility:redstone_scan:count=0:first=none";
        }
        BlockPos origin = center == null ? world.getSpawnPos() : center;
        int scan = Math.min(REDSTONE_SCAN_RADIUS, Math.max(0, radius));
        java.util.Set<String> found = new java.util.LinkedHashSet<>();
        for (BlockPos pos : BlockPos.iterate(origin.add(-scan, -2, -scan), origin.add(scan, 2, scan))) {
            String type = deviceType(world.getBlockState(pos));
            if (!"unknown".equals(type) && !type.startsWith("block.minecraft")) {
                found.add(type);
            }
        }
        String first = found.isEmpty() ? "none" : found.iterator().next();
        return "utility:redstone_scan:count=" + found.size() + ":first=" + first;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }

    private String registryMode(String type, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "alarm";
        }
        if (containsAny(context, "failure", "failed", "error", "invalid", "blocked")) {
            return "repair";
        }
        if (containsAny(type, "lever", "piston", "hopper", "dispenser", "dropper")) {
            return "device";
        }
        return "scan";
    }

    private String registryFocus(String type, String context) {
        if (containsAny(context, "bell", "raid", "alarm")) {
            return "alarm";
        }
        if (containsAny(context, "toggle", "redstone") || containsAny(type, "lever", "piston", "hopper", "dispenser", "dropper")) {
            return "interaction";
        }
        return "utility";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
