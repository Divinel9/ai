package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class AnimalIntegratorTick {
    static final int SUBSYSTEM_COUNT = 30;
    static final int STAGGER_OFFSET = 3;
    static final double TICK_BUDGET_MS = 2.0D;
    static final int ANIMAL_INTEGRATOR_INTERVAL = 20;

    private final AnimalAlertSystem alertSystem = new AnimalAlertSystem();
    private final AnimalDailyRoutine dailyRoutine = new AnimalDailyRoutine();
    private final AnimalCensus animalCensus = new AnimalCensus();
    private final AnimalSystemHealthCheck animalSystemHealthCheck = new AnimalSystemHealthCheck();

    String tick(long currentTick, ServerWorld world) {
        if (Math.floorMod(currentTick, ANIMAL_INTEGRATOR_INTERVAL) != 0L) {
            return "animal:integrator:tick=skip";
        }
        Map<String, Integer> census = this.animalCensus.conductCensus(world, BlockPos.ORIGIN, AnimalCensus.CENSUS_DEFAULT_RADIUS);
        List<String> routine = dailyRoutine.generateDailyRoutine(List.of("primary"), currentTick);
        int hostiles = alertSystem.checkHostileNearPen(BlockPos.ORIGIN, AnimalAlertSystem.ALERT_HOSTILE_RADIUS, world);
        String grade = this.animalSystemHealthCheck.grade(hostiles == 0, hostiles == 0 ? 100 : 60, 1.0D);
        return "animal:integrator:tick=run:hostiles=" + hostiles
            + ":routine=" + routine.size();
    }

    NbtCompound sanitizeSnapshot(NbtCompound snapshot) {
        NbtCompound safeSnapshot = snapshot == null ? new NbtCompound() : snapshot.copy();
        if (!safeSnapshot.contains("animal_census")) {
            safeSnapshot.put("animal_census", new NbtCompound());
        }
        if (!safeSnapshot.contains("animal_pens")) {
            safeSnapshot.put("animal_pens", new NbtCompound());
        }
        if (!safeSnapshot.contains("event")) {
            safeSnapshot.putString("event", "none");
        }
        return safeSnapshot;
    }

    String emitNbtCode(NbtCompound snapshot) {
        NbtCompound safeSnapshot = sanitizeSnapshot(snapshot);
        return "animal:integrator_nbt:census="
            + safeSnapshot.getCompound("animal_census").getKeys().size()
            + ":pens="
            + safeSnapshot.getCompound("animal_pens").getKeys().size();
    }
}
