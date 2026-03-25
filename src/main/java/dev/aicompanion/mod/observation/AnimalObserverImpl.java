package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Counts animals by type near the companion, detects baby animals and pens.
 * <p>
 * Interval: 40 ticks. Top-k: 6. Budget: 600 micros.
 * Scan radius: 20 blocks.
 */
final class AnimalObserverImpl implements EnvironmentObserver {

    private static final double SCAN_RADIUS = 20.0;

    @Override
    public String id() { return "animal"; }

    @Override
    public int intervalTicks() { return 40; }

    @Override
    public int topK() { return 6; }

    @Override
    public int budgetMicros() { return 600; }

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

        List<AnimalEntity> animals = serverWorld.getEntitiesByClass(
            AnimalEntity.class, scanBox, e -> e.isAlive() && !e.isRemoved()
        );

        // Count by type
        Map<String, Integer> typeCounts = new HashMap<>();
        Map<String, BlockPos> typePos = new HashMap<>();
        int babyCount = 0;

        for (AnimalEntity animal : animals) {
            String typeName = animal.getType().getUntranslatedName();
            typeCounts.merge(typeName, 1, Integer::sum);
            typePos.putIfAbsent(typeName, animal.getBlockPos());

            if (animal.isBaby()) {
                babyCount++;
            }
        }

        List<ObservationResult> results = new ArrayList<>();

        // One result per animal type
        for (Map.Entry<String, Integer> entry : typeCounts.entrySet()) {
            String type = entry.getKey();
            int count = entry.getValue();
            BlockPos pos = typePos.get(type);

            // Priority: more animals = higher priority, capped at 80
            int priority = Math.min(80, count * 15);

            results.add(new ObservationResult(
                "animal",
                type + " x" + count + " near " + pos.getX() + "," + pos.getY() + "," + pos.getZ(),
                priority,
                pos
            ));
        }

        // Baby animals observation
        if (babyCount > 0) {
            results.add(new ObservationResult(
                "baby_animal",
                babyCount + " baby animals nearby",
                babyCount * 10,
                center
            ));
        }

        return results;
    }
}
