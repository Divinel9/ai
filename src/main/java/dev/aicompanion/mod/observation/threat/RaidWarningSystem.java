package dev.aicompanion.mod.observation.threat;

import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class RaidWarningSystem {
    public static final int RAID_CHECK_RADIUS = 96;
    private static final double VILLAGE_BOUNDARY_CHECK_RADIUS = 64.0D;
    private static final int RUN_INTERVAL = 10;
    private static final int OFFSET = 8;
    private static final int CACHE_VALID_TICKS = 10;
    private long lastCheckTick = Long.MIN_VALUE;
    private Optional<RaidAlert> cachedAlert = Optional.empty();

    public Optional<RaidAlert> checkRaidStatus(ServerWorld world, BlockPos pos) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastCheckTick <= CACHE_VALID_TICKS) {
            return this.cachedAlert;
        }
        if (world == null || pos == null) {
            return Optional.empty();
        }
        Box box = Box.of(pos.toCenterPos(), RAID_CHECK_RADIUS * 2.0D, RAID_CHECK_RADIUS * 2.0D, RAID_CHECK_RADIUS * 2.0D);
        int raiderCount = world.getEntitiesByClass(RaiderEntity.class, box, RaiderEntity::isAlive).size();
        int wave = estimateWave(raiderCount);
        this.lastCheckTick = tick;
        this.cachedAlert = detectRaid(raiderCount, pos).map(alert -> new RaidAlert(alert.center(), wave, alert.raidersRemaining(), hasBadOmenCarrier(world, pos)));
        return this.cachedAlert;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }

    public int severityScore(RaidAlert alert) {
        if (alert == null) {
            return 0;
        }
        int wavePressure = Math.min(48, alert.wave() * 8);
        int raiderPressure = Math.min(42, alert.raidersRemaining() * 4);
        int omenPressure = alert.badOmenCarrierNearby() ? 10 : 0;
        return Math.max(0, Math.min(100, wavePressure + raiderPressure + omenPressure));
    }

    public String emitCode(RaidAlert alert) {
        if (alert == null) {
            return "observation:raid:level=safe:wave=0:raiders=0";
        }
        return "observation:raid:level="
            + (severityScore(alert) >= 50 ? "danger" : "caution")
            + ":wave="
            + alert.wave()
            + ":raiders="
            + alert.raidersRemaining();
    }

    static Optional<RaidAlert> detectRaid(int raiderCount, BlockPos pos) {
        if (raiderCount <= 0) {
            return Optional.empty();
        }
        int wave = Math.max(1, Math.min(8, (raiderCount + 2) / 3));
        return Optional.of(new RaidAlert(pos, wave, raiderCount, false));
    }

    private int estimateWave(int raiderCount) {
        return Math.max(1, Math.min(8, (raiderCount + 2) / 3));
    }

    private boolean hasBadOmenCarrier(ServerWorld world, BlockPos pos) {
        return !world.getEntitiesByClass(PlayerEntity.class, new Box(pos).expand(VILLAGE_BOUNDARY_CHECK_RADIUS), player -> player.isAlive() && hasOmenEffect(player)).isEmpty();
    }

    private boolean hasOmenEffect(PlayerEntity player) {
        for (StatusEffectInstance effect : player.getStatusEffects()) {
            if (effect == null) {
                continue;
            }
            String effectId = Registries.STATUS_EFFECT.getId(effect.getEffectType().value()).getPath();
            if (effectId.contains("omen")) {
                return true;
            }
        }
        return false;
    }

    public record RaidAlert(BlockPos center, int wave, int raidersRemaining, boolean badOmenCarrierNearby) {
        public RaidAlert {
            center = center == null ? BlockPos.ORIGIN : center.toImmutable();
            wave = Math.max(1, wave);
            raidersRemaining = Math.max(0, raidersRemaining);
        }
    }
}
