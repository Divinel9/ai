package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class ExplosionDetector {
    public static final int EXPLOSION_DETECT_RADIUS = 32;
    private static final int TNT_FUSE_TICKS = 80;
    private static final double CREEPER_IGNITION_RANGE = 3.0D;
    private static final double FIREBALL_SPEED_ESTIMATE = 1.0D;
    private static final int RUN_INTERVAL = 5;
    private static final int CACHE_VALID_TICKS = 5;
    private long lastScanTick = Long.MIN_VALUE;
    private List<ExplosionThreat> cachedThreats = List.of();

    public boolean isWithinRange(BlockPos origin, BlockPos explosionPos) {
        return origin != null && explosionPos != null && origin.isWithinDistance(explosionPos, EXPLOSION_DETECT_RADIUS);
    }

    public String emitCode(BlockPos pos, String sourceType) {
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        String safeSource = sourceType == null || sourceType.isBlank() ? "unknown" : sourceType;
        return "observation:explosion_detected:pos="
            + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":source=" + safeSource;
    }

    public Optional<String> detect(BlockPos origin, BlockPos explosionPos, String sourceType) {
        return isWithinRange(origin, explosionPos) ? Optional.of(emitCode(explosionPos, sourceType)) : Optional.empty();
    }

    public List<ExplosionThreat> detect(ServerWorld world, BlockPos center) {
        return detect(world, center, world == null ? 0L : world.getTime());
    }

    public List<ExplosionThreat> detect(ServerWorld world, BlockPos center, long tick) {
        if (!shouldRun(tick) && tick - this.lastScanTick <= CACHE_VALID_TICKS) {
            return this.cachedThreats;
        }
        if (world == null || center == null) {
            return List.of();
        }
        List<ExplosionThreat> threats = new ArrayList<>();
        for (Entity entity : world.getOtherEntities(null, new Box(center).expand(EXPLOSION_DETECT_RADIUS), Entity::isAlive)) {
            String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
            if (entityId.contains("tnt")) {
                threats.add(new ExplosionThreat(entity.getBlockPos().toImmutable(), "tnt", TNT_FUSE_TICKS, 4.0D));
            } else if (entityId.contains("creeper") && entity.getBlockPos().isWithinDistance(center, CREEPER_IGNITION_RANGE)) {
                threats.add(new ExplosionThreat(entity.getBlockPos().toImmutable(), "creeper", 30, 3.0D));
            } else if (entityId.contains("fireball")) {
                int eta = (int) Math.ceil(entity.getBlockPos().getSquaredDistance(center) / Math.max(FIREBALL_SPEED_ESTIMATE, 1.0D));
                threats.add(new ExplosionThreat(entity.getBlockPos().toImmutable(), "fireball", eta, 1.0D));
            }
        }
        this.lastScanTick = Math.max(0L, tick);
        this.cachedThreats = List.copyOf(threats);
        return this.cachedThreats;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - 1L, RUN_INTERVAL) == 0L;
    }

    public record ExplosionThreat(BlockPos pos, String sourceType, int ticksUntilExplosion, double radius) {
        public ExplosionThreat {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            sourceType = sourceType == null || sourceType.isBlank() ? "unknown" : sourceType;
            ticksUntilExplosion = Math.max(0, ticksUntilExplosion);
            radius = Math.max(0.0D, radius);
        }
    }
}
