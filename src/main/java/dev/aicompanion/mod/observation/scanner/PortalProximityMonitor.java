package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class PortalProximityMonitor {
    public static final int PORTAL_ALERT_DISTANCE = 16;

    public Optional<PortalInfo> checkProximity(ServerWorld world, BlockPos pos, int radius) {
        if (world == null || pos == null) {
            return Optional.empty();
        }
        int safeRadius = Math.max(1, radius);
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -safeRadius; y <= safeRadius; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockPos candidate = pos.add(x, y, z);
                    BlockState state = world.getBlockState(candidate);
                    if (state.isOf(Blocks.NETHER_PORTAL)) {
                        return Optional.of(new PortalInfo("nether", (int) Math.round(Math.sqrt(pos.getSquaredDistance(candidate))), candidate));
                    }
                    if (state.isOf(Blocks.END_PORTAL) || state.isOf(Blocks.END_PORTAL_FRAME)) {
                        return Optional.of(new PortalInfo("end", (int) Math.round(Math.sqrt(pos.getSquaredDistance(candidate))), candidate));
                    }
                }
            }
        }
        return Optional.empty();
    }

    static Optional<PortalInfo> fromSample(String type, int distance, BlockPos pos) {
        if (type == null || type.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new PortalInfo(type, distance, pos));
    }

    public record PortalInfo(String type, int distance, BlockPos pos) {
        public PortalInfo {
            type = type == null || type.isBlank() ? "unknown" : type;
            distance = Math.max(0, distance);
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        }
    }
}
