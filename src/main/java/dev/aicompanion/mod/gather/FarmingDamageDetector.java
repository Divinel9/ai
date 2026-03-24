package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingDamageDetector {
    static final String TYPE_NONE = "none";
    static final String TYPE_WATER = "water_overflow";
    static final String TYPE_CROP = "crop_destroyed";
    static final String TYPE_FIELD = "field_broken";

    record DamageReport(String type, int affectedBlocks) {}

    DamageReport inspect(FarmingTaskController.FieldBounds field, ServerWorld world) {
        if (field == null || world == null || field.area() <= 0) {
            return new DamageReport(TYPE_NONE, 0);
        }
        int flooded = 0;
        int missingFarmland = 0;
        int missingCrops = 0;
        for (BlockPos pos : BlockPos.iterate(field.min(), field.max())) {
            BlockState state = world.getBlockState(pos);
            if (state.isOf(Blocks.WATER)) {
                flooded++;
            } else if (!state.isOf(Blocks.FARMLAND)) {
                missingFarmland++;
            } else if (world.getBlockState(pos.up()).isAir()) {
                missingCrops++;
            }
        }
        if (flooded > 0) {
            return new DamageReport(TYPE_WATER, flooded);
        }
        if (missingCrops > 0) {
            return new DamageReport(TYPE_CROP, missingCrops);
        }
        if (missingFarmland > 0) {
            return new DamageReport(TYPE_FIELD, missingFarmland);
        }
        return new DamageReport(TYPE_NONE, 0);
    }

    String emitCode(DamageReport report) {
        DamageReport normalized = report == null ? new DamageReport(TYPE_NONE, 0) : report;
        return "farm:damage:type=" + normalize(normalized.type()) + ":affected=" + Math.max(0, normalized.affectedBlocks());
    }

    private String normalize(String type) {
        return type == null || type.isBlank() ? TYPE_NONE : type.toLowerCase(Locale.ROOT);
    }
}
