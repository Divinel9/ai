package dev.aicompanion.mod.gather;

import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;

public final class IceSlipDetector {
    private static final Set<String> ICE_BLOCK_TYPES = Set.of("ice", "packed_ice", "blue_ice", "frosted_ice");

    private IceSlipDetector() {
    }

    public static boolean isOnIce(BlockState belowBlock) {
        if (belowBlock == null) {
            return false;
        }
        return ICE_BLOCK_TYPES.contains(Registries.BLOCK.getId(belowBlock.getBlock()).getPath());
    }

    public static String emitIceWarning() {
        return "env:surface:ice_slippery";
    }
}
