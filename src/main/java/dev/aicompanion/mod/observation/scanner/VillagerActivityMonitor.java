package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.village.VillagerProfession;

public final class VillagerActivityMonitor {
    public static final int VILLAGER_MONITOR_RADIUS = 48;
    private static final int RUN_INTERVAL = 20;
    private static final int OFFSET = 8;
    private long lastSampleTick = Long.MIN_VALUE;
    private List<VillagerActivity> cachedActivities = List.of();

    public List<VillagerActivity> monitorVillagers(ServerWorld world, BlockPos center, int radius) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastSampleTick <= RUN_INTERVAL) {
            return this.cachedActivities;
        }
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        Box box = Box.of(center.toCenterPos(), safeRadius * 2.0D, safeRadius * 2.0D, safeRadius * 2.0D);
        List<VillagerActivity> villagers = new ArrayList<>();
        for (VillagerEntity villager : world.getEntitiesByClass(VillagerEntity.class, box, VillagerEntity::isAlive)) {
            villagers.add(monitorVillager(
                professionId(villager.getVillagerData().getProfession()),
                !villager.getOffers().isEmpty(),
                villager.isSleeping(),
                villager.getVillagerData().getLevel() > 1));
        }
        this.lastSampleTick = tick;
        this.cachedActivities = List.copyOf(villagers);
        return this.cachedActivities;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }

    static VillagerActivity monitorVillager(String profession, boolean canTrade, boolean sleeping) {
        return monitorVillager(profession, canTrade, sleeping, false);
    }

    static VillagerActivity monitorVillager(String profession, boolean canTrade, boolean sleeping, boolean hasJobSite) {
        return new VillagerActivity(defaultProfession(profession), canTrade, sleeping, (canTrade || hasJobSite) && !sleeping);
    }

    private static String professionId(VillagerProfession profession) {
        if (profession == null) {
            return "none";
        }
        return Registries.VILLAGER_PROFESSION.getId(profession).getPath();
    }

    private static String defaultProfession(String profession) {
        return profession == null || profession.isBlank() ? "none" : profession;
    }

    public record VillagerActivity(String profession, boolean canTrade, boolean sleeping, boolean active) {
        public VillagerActivity {
            profession = defaultProfession(profession);
        }
    }
}
