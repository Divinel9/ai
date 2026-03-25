package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * Scans for hostile entities near the companion.
 * <p>
 * Interval: 10 ticks. Top-k: 5. Budget: 500 micros.
 * Scan radius: 24 blocks.
 * Prioritizes by inverse distance and mob type (creepers score highest).
 */
final class ThreatObserverImpl implements EnvironmentObserver {

    private static final double SCAN_RADIUS = 24.0;
    private static final int CREEPER_BONUS = 50;

    @Override
    public String id() { return "threat"; }

    @Override
    public int intervalTicks() { return 10; }

    @Override
    public int topK() { return 5; }

    @Override
    public int budgetMicros() { return 500; }

    @Override
    public List<ObservationResult> observe(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return List.of();
        }

        BlockPos center = companion.getBlockPos();
        Box scanBox = new Box(
            center.getX() - SCAN_RADIUS, center.getY() - SCAN_RADIUS, center.getZ() - SCAN_RADIUS,
            center.getX() + SCAN_RADIUS, center.getY() + SCAN_RADIUS, center.getZ() + SCAN_RADIUS
        );

        List<HostileEntity> hostiles = serverWorld.getEntitiesByClass(
            HostileEntity.class, scanBox, e -> e.isAlive() && !e.isRemoved()
        );

        List<ObservationResult> results = new ArrayList<>();
        for (HostileEntity hostile : hostiles) {
            double dist = companion.distanceTo(hostile);
            if (dist > SCAN_RADIUS) continue;

            // Priority: closer = higher, capped at 100. Creepers get a bonus.
            int basePriority = Math.max(1, (int) (100.0 - (dist * 4.0)));
            boolean isCreeper = hostile instanceof CreeperEntity;
            int priority = isCreeper ? basePriority + CREEPER_BONUS : basePriority;

            String typeName = hostile.getType().getUntranslatedName();
            String type = isCreeper ? "creeper" : "hostile";
            BlockPos pos = hostile.getBlockPos();

            String desc = typeName + " at " + pos.getX() + "," + pos.getY() + "," + pos.getZ()
                + " dist=" + String.format("%.1f", dist)
                + " hp=" + String.format("%.0f", hostile.getHealth());

            results.add(new ObservationResult(type, desc, priority, pos));
        }

        return results;
    }
}
