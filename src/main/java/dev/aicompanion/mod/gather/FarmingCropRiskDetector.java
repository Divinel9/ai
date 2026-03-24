package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingCropRiskDetector {
    static final String RISK_NONE = "none";
    static final String RISK_LAVA = "lava";
    static final String RISK_FLOOD = "flood";

    String detectRisk(FarmingTaskController.FieldBounds field, ServerWorld world) {
        if (field == null || world == null || field.area() <= 0) {
            return RISK_NONE;
        }
        for (BlockPos pos : BlockPos.iterate(field.min().add(-2, -1, -2), field.max().add(2, 1, 2))) {
            if (world.getBlockState(pos).isOf(Blocks.LAVA)) {
                return RISK_LAVA;
            }
            if (world.getBlockState(pos).isOf(Blocks.WATER) && !pos.isWithinDistance(field.min(), 1.5D) && !pos.isWithinDistance(field.max(), 1.5D)) {
                return RISK_FLOOD;
            }
        }
        return RISK_NONE;
    }

    String emitCode(String riskType, FarmingTaskController.FieldBounds field) {
        String fieldId = field == null
            ? "0,0-0,0"
            : field.min().getX() + "," + field.min().getZ() + "-" + field.max().getX() + "," + field.max().getZ();
        return "farm:crop_risk:type=" + normalize(riskType) + ":field=" + fieldId;
    }

    private String normalize(String riskType) {
        return riskType == null || riskType.isBlank() ? RISK_NONE : riskType.toLowerCase(Locale.ROOT);
    }
}
