package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class AnimalPenningAutomation {
    static final int PENNING_BATCH_SIZE = 4;

    record PenningPlan(String animalType, BlockPos penPos, int targetCount, int batchCount) {}

    PenningPlan automatePenning(String animalType, BlockPos penPos, int targetCount) {
        int normalizedTarget = Math.max(0, targetCount);
        int batchCount = normalizedTarget == 0 ? 0 : (int) Math.ceil(normalizedTarget / (double) PENNING_BATCH_SIZE);
        return new PenningPlan(
            animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT),
            penPos == null ? BlockPos.ORIGIN : penPos.toImmutable(),
            normalizedTarget,
            batchCount
        );
    }

    String emitCode(PenningPlan plan) {
        PenningPlan safePlan = plan == null ? new PenningPlan("animal", BlockPos.ORIGIN, 0, 0) : plan;
        return "animal:penning:type=" + safePlan.animalType()
            + ":pen=" + safePlan.penPos().getX() + "," + safePlan.penPos().getY() + "," + safePlan.penPos().getZ()
            + ":target=" + safePlan.targetCount()
            + ":batches=" + safePlan.batchCount();
    }
}
