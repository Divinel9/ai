package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class AnimalEmergencyEvacuation {
    static final int EVACUATION_PRIORITY_BABY = 0;
    static final double SAFE_ZONE_MIN_DISTANCE = 48.0D;

    record EvacuationPlan(BlockPos penPos, String threatType, BlockPos safezone, int priority, int distance) {}

    EvacuationPlan planEvacuation(BlockPos penPos, String threatType, BlockPos safezone) {
        BlockPos source = penPos == null ? BlockPos.ORIGIN : penPos.toImmutable();
        BlockPos target = safezone == null ? BlockPos.ORIGIN : safezone.toImmutable();
        int distance = Math.abs(source.getX() - target.getX())
            + Math.abs(source.getY() - target.getY())
            + Math.abs(source.getZ() - target.getZ());
        int priority = "baby".equalsIgnoreCase(threatType) ? EVACUATION_PRIORITY_BABY : 1;
        return new EvacuationPlan(source, threatType == null || threatType.isBlank() ? "unknown" : threatType.toLowerCase(java.util.Locale.ROOT), target, priority, distance);
    }

    boolean isSafeDistance(BlockPos source, BlockPos target) {
        if (source == null || target == null) {
            return false;
        }
        return Math.sqrt(source.getSquaredDistance(target)) >= SAFE_ZONE_MIN_DISTANCE;
    }

    String emitCode(EvacuationPlan plan) {
        EvacuationPlan safePlan = plan == null ? new EvacuationPlan(BlockPos.ORIGIN, "unknown", BlockPos.ORIGIN, 1, 0) : plan;
        return "animal:evacuate:threat=" + safePlan.threatType()
            + ":from=" + safePlan.penPos().getX() + "," + safePlan.penPos().getY() + "," + safePlan.penPos().getZ()
            + ":to=" + safePlan.safezone().getX() + "," + safePlan.safezone().getY() + "," + safePlan.safezone().getZ()
            + ":priority=" + safePlan.priority()
            + ":distance=" + safePlan.distance();
    }
}
