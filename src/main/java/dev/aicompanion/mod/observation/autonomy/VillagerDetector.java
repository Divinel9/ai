package dev.aicompanion.mod.observation.autonomy;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class VillagerDetector {
    public static final int VILLAGE_SCAN_RADIUS = 48;
    public static final int VILLAGE_MIN_VILLAGERS = 5;
    public static final int VILLAGE_DUPLICATE_RANGE = 64;
    private static final int RUN_INTERVAL = 20;
    private static final int OFFSET = 14;
    private static final int CACHE_VALID_TICKS = 20;
    private long lastVillageTick = Long.MIN_VALUE;
    private Optional<VillageReport> cachedVillage = Optional.empty();

    public Optional<String> detectVillager(List<String> nearbyEntities) {
        if (nearbyEntities == null || nearbyEntities.isEmpty()) {
            return Optional.empty();
        }
        return nearbyEntities.stream()
            .map(entity -> entity == null ? "" : entity.toLowerCase(Locale.ROOT))
            .filter(entity -> entity.contains("villager"))
            .findFirst()
            .map(entity -> emitSuggestion(entity.contains("farmer") ? "farmer" : "villager"));
    }

    public boolean detectVillage(ServerWorld world, BlockPos center) {
        return analyzeVillage(world, center).isPresent();
    }

    public Optional<VillageReport> analyzeVillage(ServerWorld world, BlockPos center) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastVillageTick <= CACHE_VALID_TICKS) {
            return this.cachedVillage;
        }
        if (world == null || center == null) {
            return Optional.empty();
        }
        List<VillagerEntity> villagers = world.getEntitiesByClass(
            VillagerEntity.class,
            new net.minecraft.util.math.Box(center).expand(VILLAGE_SCAN_RADIUS),
            Entity::isAlive
        );
        if (villagers.size() < VILLAGE_MIN_VILLAGERS) {
            this.lastVillageTick = Math.max(0L, tick);
            this.cachedVillage = Optional.empty();
            return Optional.empty();
        }
        BlockPos averagePos = BlockPos.ofFloored(
            villagers.stream().mapToDouble(Entity::getX).average().orElse(center.getX()),
            villagers.stream().mapToDouble(Entity::getY).average().orElse(center.getY()),
            villagers.stream().mapToDouble(Entity::getZ).average().orElse(center.getZ())
        );
        this.lastVillageTick = Math.max(0L, tick);
        this.cachedVillage = Optional.of(new VillageReport(villagers.size(), averagePos.toImmutable()));
        return this.cachedVillage;
    }

    public String emitVillageCode(int count, BlockPos pos) {
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        return "observation:village_detected:count=" + Math.max(0, count)
            + ":pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ();
    }

    public String emitSuggestion(String villagerType) {
        String safeType = villagerType == null || villagerType.isBlank() ? "villager" : villagerType;
        return "suggestion:villager_found:" + safeType;
    }

    public Optional<String> detectTrader(List<String> nearbyEntities, BlockPos pos) {
        if (nearbyEntities == null || nearbyEntities.isEmpty() || pos == null) {
            return Optional.empty();
        }
        return nearbyEntities.stream()
            .map(entity -> entity == null ? "" : entity.toLowerCase(Locale.ROOT))
            .filter(entity -> entity.contains("wandering_trader"))
            .findFirst()
            .map(entity -> "observation:trader_spotted:pos="
                + pos.getX() + "," + pos.getY() + "," + pos.getZ()
                + ":profession=wandering_trader");
    }

    public record VillageReport(int count, BlockPos pos) {
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
