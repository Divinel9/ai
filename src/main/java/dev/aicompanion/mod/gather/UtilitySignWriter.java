package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class UtilitySignWriter {
    private final UtilityAdvancedCoordinator advancedCoordinator = new UtilityAdvancedCoordinator();

    String emitCode(BlockPos pos, List<String> lines) {
        return this.advancedCoordinator.signCode(pos, lines);
    }
}
