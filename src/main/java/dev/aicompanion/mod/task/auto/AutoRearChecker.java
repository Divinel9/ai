package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class AutoRearChecker {
    public static final int REAR_CHECK_INTERVAL_TICKS = 100;
    private static final double REAR_SCAN_RADIUS = 6.0D;
    private static final String REAR_WARNING_PREFIX = "warning:rear";
    private long lastCheckTick = Long.MIN_VALUE / 4L;

    public Optional<String> checkBehind(CompanionEntity companion, ServerWorld world) {
        return checkBehind(companion, world, 0L);
    }

    Optional<String> checkBehind(CompanionEntity companion, ServerWorld world, long gameTick) {
        if (companion == null || world == null || gameTick - lastCheckTick < REAR_CHECK_INTERVAL_TICKS) {
            return Optional.empty();
        }
        lastCheckTick = gameTick;
        BlockPos origin = companion.getBlockPos();
        Box box = new Box(origin).expand(REAR_SCAN_RADIUS);
        List<HostileEntity> hostiles = world.getEntitiesByClass(HostileEntity.class, box, HostileEntity::isAlive).stream()
            .filter(hostile -> isBehind(companion, origin, hostile.getBlockPos()))
            .toList();
        if (hostiles.isEmpty()) {
            return Optional.empty();
        }
        int nearestDistance = hostiles.stream()
            .map(HostileEntity::getBlockPos)
            .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(origin)))
            .map(pos -> (int) Math.round(Math.sqrt(pos.getSquaredDistance(origin))))
            .orElse(0);
        return Optional.of(REAR_WARNING_PREFIX + ":hostiles=" + hostiles.size() + ":nearest=" + nearestDistance);
    }

    private static boolean isBehind(CompanionEntity companion, BlockPos origin, BlockPos hostilePos) {
        double yawRadians = Math.toRadians(companion.getYaw());
        double facingX = -Math.sin(yawRadians);
        double facingZ = Math.cos(yawRadians);
        double relativeX = hostilePos.getX() - origin.getX();
        double relativeZ = hostilePos.getZ() - origin.getZ();
        return facingX * relativeX + facingZ * relativeZ < 0.0D;
    }
}
