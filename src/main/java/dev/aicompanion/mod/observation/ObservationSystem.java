package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class ObservationSystem {
    private static final int SPAWNER_SCAN_RADIUS = 8;
    private static final double SURROUNDINGS_RANGE = 16.0D;
    private final Set<Long> reportedSpawners = new HashSet<>();

    public String tick(CompanionEntity companion) {
        if (!(companion != null && companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        BlockPos center = companion.getBlockPos();
        for (int dx = -SPAWNER_SCAN_RADIUS; dx <= SPAWNER_SCAN_RADIUS; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -SPAWNER_SCAN_RADIUS; dz <= SPAWNER_SCAN_RADIUS; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (!serverWorld.getBlockState(pos).isOf(Blocks.SPAWNER)) {
                        continue;
                    }
                    long packed = pos.asLong();
                    if (this.reportedSpawners.add(packed)) {
                        companion.getMemorySystem().rememberPointOfInterest("spawner", "spawner", pos, serverWorld.getTime());
                        companion.getBehaviorSettings().setLastWorkCycleSummary("observation:spawner:pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ());
                        return ResponseTemplateLoader.get("observation.spawner_found", "dialogue:observation:spawner_found");
                    }
                }
            }
        }
        return "";
    }

    public String describeSurroundings(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return ResponseTemplateLoader.get("observation.nothing", "dialogue:observation:nothing");
        }
        List<String> visibleEntities = companion.getWorld().getOtherEntities(companion, companion.getBoundingBox().expand(SURROUNDINGS_RANGE), Entity::isAlive).stream()
            .filter(companion::canSee)
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .map(entity -> Registries.ENTITY_TYPE.getId(entity.getType()).getPath())
            .distinct()
            .limit(4)
            .toList();
        HitResult hitResult = companion.raycast(8.0D, (float) 0.0D, false);
        String blockId = "";
        if (hitResult instanceof BlockHitResult blockHit && hitResult.getType() == HitResult.Type.BLOCK) {
            blockId = Registries.BLOCK.getId(companion.getWorld().getBlockState(blockHit.getBlockPos()).getBlock()).getPath();
        }
        if (visibleEntities.isEmpty() && blockId.isBlank()) {
            return ResponseTemplateLoader.get("observation.nothing", "dialogue:observation:nothing");
        }
        String details = visibleEntities.stream().collect(Collectors.joining(", "));
        if (!blockId.isBlank()) {
            details = details.isBlank() ? blockId : details + ", " + blockId;
        }
        return ResponseTemplateLoader.get("observation.surroundings", "dialogue:observation:surroundings") + " [" + details + "]";
    }

    public String describeLocation(CompanionEntity companion) {
        if (companion == null) {
            return ResponseTemplateLoader.get("observation.location", "dialogue:observation:location");
        }
        BlockPos pos = companion.getBlockPos();
        return ResponseTemplateLoader.get("observation.location", "dialogue:observation:location")
            + " [x=" + pos.getX() + ", y=" + pos.getY() + ", z=" + pos.getZ() + "]";
    }

    public String describeBiome(CompanionEntity companion) {
        if (!(companion != null && companion.getWorld() instanceof ServerWorld serverWorld)) {
            return ResponseTemplateLoader.get("observation.nothing", "dialogue:observation:nothing");
        }
        String biome = serverWorld.getBiome(companion.getBlockPos())
            .getKey()
            .map(key -> key.getValue().getPath())
            .orElse("unknown");
        return ResponseTemplateLoader.get("observation.biome", "dialogue:observation:biome") + " [" + biome + "]";
    }

    public String describeTime(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return ResponseTemplateLoader.get("observation.time", "dialogue:observation:time");
        }
        long ticks = Math.floorMod(companion.getWorld().getTimeOfDay(), 24000L);
        int minutes = (int) Math.floorMod((ticks + 6000L) * 60L / 1000L, 1440L);
        int hours = minutes / 60;
        int remainder = minutes % 60;
        return ResponseTemplateLoader.get("observation.time", "dialogue:observation:time")
            + " [" + String.format(java.util.Locale.ROOT, "%02d:%02d", hours, remainder) + "]";
    }

    public String describeWeather(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return ResponseTemplateLoader.get("observation.weather", "dialogue:observation:weather");
        }
        String weather = companion.getWorld().isThundering() ? "thunder" : (companion.getWorld().isRaining() ? "rain" : "clear");
        return ResponseTemplateLoader.get("observation.weather", "dialogue:observation:weather") + " [" + weather + "]";
    }

    public String listPois(CompanionEntity companion) {
        if (companion == null || companion.getMemorySystem() == null) {
            return ResponseTemplateLoader.get("memory.no_pois", "dialogue:memory:no_pois");
        }
        List<PointOfInterestMemory> pois = companion.getMemorySystem().snapshotPointsOfInterest().stream()
            .sorted(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed())
            .limit(6)
            .toList();
        if (pois.isEmpty()) {
            return ResponseTemplateLoader.get("memory.no_pois", "dialogue:memory:no_pois");
        }
        String body = pois.stream()
            .map(poi -> poi.label() + "=" + poi.position().getX() + "," + poi.position().getY() + "," + poi.position().getZ())
            .collect(Collectors.joining(" / "));
        return ResponseTemplateLoader.get("memory.poi_list", "dialogue:memory:poi_list") + " [" + body + "]";
    }

    public void gestureObserve(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        companion.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        Box scanBox = companion.getBoundingBox().expand(SURROUNDINGS_RANGE);
        companion.getWorld().getOtherEntities(companion, scanBox, Entity::isAlive).stream()
            .filter(companion::canSee)
            .min(Comparator.comparingDouble(companion::squaredDistanceTo))
            .ifPresent(entity -> companion.getLookControl().lookAt(entity, (float) 30.0D, (float) 30.0D));
    }
}
