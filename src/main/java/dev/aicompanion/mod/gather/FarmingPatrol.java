package dev.aicompanion.mod.gather;

final class FarmingPatrol {
    static final int PATROL_INTERVAL_TICKS = 600;

    record PatrolReport(int fieldsChecked, int issues) {}

    java.util.List<net.minecraft.util.math.BlockPos> getPatrolRoute(int fieldWidth, int fieldDepth) {
        java.util.List<net.minecraft.util.math.BlockPos> route = new java.util.ArrayList<>();
        int normalizedWidth = Math.max(1, fieldWidth);
        int normalizedDepth = Math.max(1, fieldDepth);
        for (int z = 0; z < normalizedDepth; z++) {
            if (z % 2 == 0) {
                for (int x = 0; x < normalizedWidth; x++) {
                    route.add(new net.minecraft.util.math.BlockPos(x, 0, z));
                }
            } else {
                for (int x = normalizedWidth - 1; x >= 0; x--) {
                    route.add(new net.minecraft.util.math.BlockPos(x, 0, z));
                }
            }
        }
        return route;
    }

    boolean shouldHarvest(String cropStage) {
        return "mature".equalsIgnoreCase(cropStage);
    }

    int getPatrolInterval() {
        return PATROL_INTERVAL_TICKS;
    }

    PatrolReport summarize(int fieldsChecked, int issues) {
        return new PatrolReport(Math.max(0, fieldsChecked), Math.max(0, issues));
    }

    String emitCode(PatrolReport report) {
        PatrolReport normalized = report == null ? new PatrolReport(0, 0) : report;
        return "farm:patrol:fields_checked=" + normalized.fieldsChecked() + ":issues=" + normalized.issues();
    }

    String emitCode(int fieldsChecked, int readyCrops) {
        return "farm:patrol:fields_checked=" + Math.max(0, fieldsChecked) + ":ready_crops=" + Math.max(0, readyCrops);
    }
}
