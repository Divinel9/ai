package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class FarmingFieldComparator {
    record ComparisonResult(BlockPos betterAnchor, double betterScore, double worseScore) {}

    double score(FarmingTaskController.FieldBounds field, int yieldCount, int dryBlocks) {
        if (field == null || field.area() <= 0) {
            return 0.0D;
        }
        double yieldPerBlock = Math.max(0, yieldCount) / (double) field.area();
        double irrigationRatio = Math.max(0.0D, (field.area() - Math.max(0, dryBlocks)) / (double) field.area());
        return (yieldPerBlock * 0.03D) + (irrigationRatio * 0.1D);
    }

    ComparisonResult compare(
        FarmingTaskController.FieldBounds left,
        int leftYield,
        int leftDryBlocks,
        FarmingTaskController.FieldBounds right,
        int rightYield,
        int rightDryBlocks
    ) {
        double leftScore = score(left, leftYield, leftDryBlocks);
        double rightScore = score(right, rightYield, rightDryBlocks);
        return leftScore >= rightScore
            ? new ComparisonResult(left == null ? BlockPos.ORIGIN : left.min(), leftScore, rightScore)
            : new ComparisonResult(right == null ? BlockPos.ORIGIN : right.min(), rightScore, leftScore);
    }

    String emitCode(ComparisonResult result) {
        ComparisonResult normalized = result == null ? new ComparisonResult(BlockPos.ORIGIN, 0.0D, 0.0D) : result;
        int delta = Math.max(0, (int) Math.round((normalized.betterScore() - normalized.worseScore()) * 100.0D));
        return "farm:field_compare:better="
            + normalized.betterAnchor().getX() + "," + normalized.betterAnchor().getZ()
            + ":delta=" + delta;
    }
}
