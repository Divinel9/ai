package dev.aicompanion.mod.gather;

final class FarmingFieldRepair {
    static final int PRIORITY_WATER = 3;
    static final int PRIORITY_FENCE = 2;
    static final int PRIORITY_TILLED_SOIL = 1;

    record RepairPlan(int blocks, int seeds) {}

    int detectDamage(int trampledBlocks, int driedBlocks, int brokenFences) {
        return Math.max(0, trampledBlocks) + Math.max(0, driedBlocks) + Math.max(0, brokenFences);
    }

    int getRepairPriority(int trampled, int dried, int broken) {
        if (Math.max(0, dried) > 0) {
            return PRIORITY_WATER;
        }
        if (Math.max(0, broken) > 0) {
            return PRIORITY_FENCE;
        }
        return PRIORITY_TILLED_SOIL;
    }

    int estimateRepairCost(int damaged) {
        return Math.max(0, damaged) * 2;
    }

    RepairPlan plan(FarmingDamageDetector.DamageReport damageReport, String cropType) {
        if (damageReport == null || damageReport.affectedBlocks() <= 0) {
            return new RepairPlan(0, 0);
        }
        int seeds = cropType == null || cropType.isBlank() ? 0 : damageReport.affectedBlocks();
        return new RepairPlan(Math.max(0, damageReport.affectedBlocks()), Math.max(0, seeds));
    }

    String emitCode(RepairPlan plan) {
        RepairPlan normalized = plan == null ? new RepairPlan(0, 0) : plan;
        return "farm:repair:blocks=" + Math.max(0, normalized.blocks()) + ":seeds=" + Math.max(0, normalized.seeds());
    }

    String emitCode(int damaged, int repaired) {
        return "farm:repair:damaged=" + Math.max(0, damaged) + ":repaired=" + Math.max(0, repaired);
    }
}
