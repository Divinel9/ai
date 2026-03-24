package dev.aicompanion.mod.gather;

final class FarmingMultiLevelPlanner {
    static final int FLOOR_HEIGHT = 4;
    static final int MAX_FLOORS = 5;

    record MultiLevelPlan(int floors, int totalArea) {}

    MultiLevelPlan plan(int baseArea, int targetArea) {
        int normalizedBase = Math.max(1, baseArea);
        int floors = Math.min(MAX_FLOORS, Math.max(1, (int) Math.ceil(Math.max(1, targetArea) / (double) normalizedBase)));
        return new MultiLevelPlan(floors, normalizedBase * floors);
    }

    int planLevels(int availableHeight, int fieldsNeeded) {
        int heightLimited = Math.max(1, Math.min(MAX_FLOORS, Math.max(1, availableHeight) / 3));
        return Math.min(heightLimited, Math.max(1, fieldsNeeded));
    }

    FarmingFieldCreator.FieldPlan getLevelLayout(int level, int width, int depth) {
        FarmingFieldCreator fieldCreator = new FarmingFieldCreator();
        int normalizedLevel = Math.max(1, level);
        return fieldCreator.planField(Math.max(1, width), Math.max(1, depth), "level_" + normalizedLevel);
    }

    int estimateTotalYield(int levels, int areaPerLevel, double yieldPerBlock) {
        return (int) Math.round(Math.max(1, levels) * Math.max(0, areaPerLevel) * Math.max(0.0D, yieldPerBlock));
    }

    String emitCode(MultiLevelPlan plan) {
        MultiLevelPlan normalized = plan == null ? new MultiLevelPlan(1, 0) : plan;
        return "farm:multilevel:floors=" + normalized.floors() + ":total_area=" + normalized.totalArea();
    }

    String emitCode(int levels, int totalArea) {
        return "farm:multilevel:floors=" + Math.max(1, levels) + ":total_area=" + Math.max(0, totalArea);
    }
}
