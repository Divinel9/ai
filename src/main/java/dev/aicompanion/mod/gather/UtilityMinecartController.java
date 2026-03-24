package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class UtilityMinecartController {
    private final UtilityMinecartTransport utilityMinecartTransport = new UtilityMinecartTransport();

    String emitCode(BlockPos start, BlockPos end, List<BlockPos> waypoints) {
        return this.utilityMinecartTransport.planMinecartRoute(start, end, waypoints);
    }
}
