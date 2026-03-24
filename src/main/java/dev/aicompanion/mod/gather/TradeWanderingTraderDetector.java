package dev.aicompanion.mod.gather;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

final class TradeWanderingTraderDetector {
    static final double TRADER_DETECT_RADIUS = 64.0D;
    static final long TRADER_DESPAWN_TICKS = 48000L;
    static final int SCAN_INTERVAL = 200;
    static final int WANDERING_TRADER_SCAN_RADIUS = 48;

    boolean detectWanderingTrader(ServerWorld world, BlockPos center, int radius) {
        if (world == null) {
            return false;
        }
        BlockPos origin = center == null ? world.getSpawnPos() : center;
        int scanRadius = Math.max(0, Math.min(WANDERING_TRADER_SCAN_RADIUS, radius));
        return !world.getEntitiesByClass(
            WanderingTraderEntity.class,
            new Box(origin).expand(scanRadius),
            trader -> trader != null && trader.isAlive() && trader.getType() == EntityType.WANDERING_TRADER
        ).isEmpty();
    }

    BlockPos findTrader(ServerWorld world, BlockPos center, int radius) {
        if (world == null) {
            return null;
        }
        BlockPos origin = center == null ? world.getSpawnPos() : center;
        int scanRadius = Math.max(0, Math.min((int) TRADER_DETECT_RADIUS, radius));
        return world.getEntitiesByClass(
            WanderingTraderEntity.class,
            new Box(origin).expand(scanRadius),
            trader -> trader != null && trader.isAlive() && trader.getType() == EntityType.WANDERING_TRADER
        ).stream().findFirst().map(WanderingTraderEntity::getBlockPos).orElse(null);
    }

    String emitCode(boolean detected, BlockPos center) {
        BlockPos pos = center == null ? BlockPos.ORIGIN : center;
        return "trade:wandering_trader:detected="
            + detected
            + ":center="
            + pos.getX()
            + ","
            + pos.getY()
            + ","
            + pos.getZ();
    }
}
