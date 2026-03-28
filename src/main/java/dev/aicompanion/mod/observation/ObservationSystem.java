package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.observation.report.DailyReport;
import dev.aicompanion.mod.observation.report.EnvironmentReport;
import dev.aicompanion.mod.observation.report.ExplorationReport;
import dev.aicompanion.mod.observation.report.SafetyReport;
import dev.aicompanion.mod.observation.report.SummaryReport;
import dev.aicompanion.mod.observation.scanner.AltitudeScanner;
import dev.aicompanion.mod.observation.scanner.BiomeScanner;
import dev.aicompanion.mod.observation.scanner.BlockScanner;
import dev.aicompanion.mod.observation.scanner.DepthScanner;
import dev.aicompanion.mod.observation.scanner.EntityScanner;
import dev.aicompanion.mod.observation.scanner.HumidityScanner;
import dev.aicompanion.mod.observation.scanner.LightScanner;
import dev.aicompanion.mod.observation.scanner.StructureScanner;
import dev.aicompanion.mod.observation.scanner.TemperatureScanner;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import dev.aicompanion.mod.AiCompanionMod;

public final class ObservationSystem {
    private static final int SPAWNER_SCAN_RADIUS = 8;
    private static final double SURROUNDINGS_RANGE = 16.0D;
    private final Set<Long> reportedSpawners = new HashSet<>();
    private final java.util.LinkedList<Long> reportedSpawnersOrder = new java.util.LinkedList<>();
    private static final int MAX_REPORTED_SPAWNERS = 256;
    private long tickCount = 0;
    private final ObservationSubsystemIntegrator obsSubIntegrator = new ObservationSubsystemIntegrator();

    public String tick(CompanionEntity companion) {
        if (!(companion != null && companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        long currentTick = serverWorld.getTime();
        tickCount++;
        try {
            this.obsSubIntegrator.tick(companion, currentTick);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[ObservationSystem] Swallowed exception", ignored);
        }
        if (tickCount % 40 != 0) {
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
                        reportedSpawnersOrder.addLast(packed);
                        if (reportedSpawners.size() > MAX_REPORTED_SPAWNERS) {
                            Long oldest = reportedSpawnersOrder.pollFirst();
                            if (oldest != null) reportedSpawners.remove(oldest);
                        }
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
        List<Entity> nearbyEntities = companion.getWorld().getOtherEntities(companion, companion.getBoundingBox().expand(SURROUNDINGS_RANGE), Entity::isAlive).stream()
            .filter(companion::canSee)
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .toList();
        List<String> visibleEntities = nearbyEntities.stream()
            .map(entity -> Registries.ENTITY_TYPE.getId(entity.getType()).getPath())
            .limit(12)
            .toList();
        HitResult hitResult = companion.raycast(8.0D, (float) 0.0D, false);
        String blockId = "";
        if (hitResult instanceof BlockHitResult blockHit && hitResult.getType() == HitResult.Type.BLOCK) {
            blockId = Registries.BLOCK.getId(companion.getWorld().getBlockState(blockHit.getBlockPos()).getBlock()).getPath();
        }
        if (visibleEntities.isEmpty() && blockId.isBlank()) {
            return ResponseTemplateLoader.get("observation.nothing", "dialogue:observation:nothing");
        }
        EntityClassificationReport entityReport = EntityClassificationReport.analyze(visibleEntities);
        ResourceScanReport resourceReport = ResourceScanReport.scan(sampleNearbyResourceBlocks(companion, blockId));
        TerrainAnalysisReport terrainReport = TerrainAnalysisReport.analyze(sampleTerrainHeights(companion));
        LightLevelReport lightReport = LightLevelReport.analyze(sampleNearbyLight(companion));
        List<String> nearbyBlockIds = sampleNearbyBlocks(companion, 4, 2);
        WaterBodyDetector waterReport = WaterBodyDetector.detect(nearbyBlockIds, false);
        VillageDetector villageReport = VillageDetector.analyze(
            countMatchingEntities(visibleEntities, "villager"),
            countMatchingBlocks(nearbyBlockIds, "bed"),
            countVillageWorkstations(nearbyBlockIds),
            containsBlock(nearbyBlockIds, "bell")
        );
        PortalStatusObserver portalReport = observeNearbyPortal(nearbyBlockIds);
        SpawnerDetector spawnerReport = observeNearbySpawner(nearbyBlockIds);
        BlockScanner blockScanner = BlockScanner.scan(nearbyBlockIds);
        EntityScanner entityScanner = EntityScanner.scan(visibleEntities);
        StructureScanner structureScanner = StructureScanner.scan(nearbyBlockIds, visibleEntities);
        ExplorationReport explorationReport = ExplorationReport.compile(
            structureScanner.primaryStructure(),
            structureScanner.detected() + resourceReport.totalBlocks(),
            dangerFromLightAndHostiles(lightReport, visibleHostileCount(companion)),
            List.of(structureScanner.primaryStructure(), blockScanner.dominantBlock())
        );
        SummaryReport summaryReport = SummaryReport.compile(
            "surroundings",
            List.of(blockScanner.dominantBlock(), entityScanner.dominantType(), structureScanner.primaryStructure()),
            explorationReport.outlook()
        );
        return ResponseTemplateLoader.get("observation.surroundings", "dialogue:observation:surroundings")
            + " ["
            + formatSurroundingsDetails(entityReport, resourceReport, terrainReport, lightReport)
            + " feature{"
            + formatFeatureDetails(waterReport, villageReport, portalReport, spawnerReport)
            + "} advanced{"
            + formatAdvancedObservationDetails(blockScanner, entityScanner, structureScanner, explorationReport, summaryReport)
            + "}"
            + "]";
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
        List<String> biomeSamples = sampleNearbyBiomes(serverWorld, companion.getBlockPos());
        BiomeAnalysisReport report = BiomeAnalysisReport.analyze(biomeSamples);
        BiomeScanner biomeScanner = BiomeScanner.scan(biomeSamples);
        EnvironmentReport environmentReport = EnvironmentReport.compile(
            biomeScanner.dominantBiome(),
            serverWorld.isThundering() ? "thunder" : (serverWorld.isRaining() ? "rain" : "clear"),
            Math.max(20, 100 - visibleHostileCount(companion) * 8)
        );
        return ResponseTemplateLoader.get("observation.biome", "dialogue:observation:biome")
            + " ["
            + formatBiomeDetails(report)
            + " advanced{"
            + formatBiomeAdvancedDetails(biomeScanner, environmentReport)
            + "}]";
    }

    public String describeTime(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return ResponseTemplateLoader.get("observation.time", "dialogue:observation:time");
        }
        long ticks = Math.floorMod(companion.getWorld().getTimeOfDay(), 24000L);
        int minutes = (int) Math.floorMod((ticks + 6000L) * 60L / 1000L, 1440L);
        int hours = minutes / 60;
        int remainder = minutes % 60;
        DaylightCycleTracker cycle = DaylightCycleTracker.track(ticks, ticks);
        List<Integer> heights = sampleTerrainHeights(companion);
        AltitudeScanner altitudeScanner = AltitudeScanner.scan(heights);
        int surfaceY = altitudeScanner.maxY();
        DepthScanner depthScanner = DepthScanner.scan(surfaceY, companion.getBlockPos().getY());
        DailyReport dailyReport = DailyReport.compile(timePhase(ticks), companion.getTaskQueue().size(), visibleHostileCount(companion));
        return ResponseTemplateLoader.get("observation.time", "dialogue:observation:time")
            + " ["
            + String.format(java.util.Locale.ROOT, "%02d:%02d", hours, remainder)
            + " "
            + cycle.summary()
            + " advanced{"
            + formatTimeAdvancedDetails(altitudeScanner, depthScanner, dailyReport)
            + "}]";
    }

    public String describeWeather(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return ResponseTemplateLoader.get("observation.weather", "dialogue:observation:weather");
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return ResponseTemplateLoader.get("observation.weather", "dialogue:observation:weather");
        }
        WeatherForecastReport weatherReport = WeatherForecastReport.analyze(new dev.aicompanion.mod.observation.scanner.WeatherForecast().forecast(serverWorld));
        LightLevelReport lightReport = LightLevelReport.analyze(sampleNearbyLight(companion));
        List<String> nearbyBlockIds = sampleNearbyBlocks(companion, 4, 2);
        LightScanner lightScanner = LightScanner.scan(sampleNearbyLight(companion));
        TemperatureScanner temperatureScanner = TemperatureScanner.scan(nearbyBlockIds);
        HumidityScanner humidityScanner = HumidityScanner.scan(nearbyBlockIds);
        DangerLevelAssessment danger = DangerLevelAssessment.assess(
            visibleHostileCount(companion),
            0,
            serverWorld.getLightLevel(companion.getBlockPos()),
            serverWorld.isThundering(),
            nearestVisibleHostileDistance(companion)
        );
        SafetyReport safetyReport = SafetyReport.compile(danger.severity(), lightScanner.darkSpots(), containsBlock(nearbyBlockIds, "door") ? 1 : 0);
        return ResponseTemplateLoader.get("observation.weather", "dialogue:observation:weather")
            + " ["
            + formatTimeWeatherDetails(timePhase(serverWorld.getTimeOfDay()), weatherReport, danger, lightReport)
            + " advanced{"
            + formatWeatherAdvancedDetails(lightScanner, temperatureScanner, humidityScanner, safetyReport)
            + "}"
            + "]";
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

    static String formatSurroundingsDetails(
        EntityClassificationReport entityReport,
        ResourceScanReport resourceReport,
        TerrainAnalysisReport terrainReport,
        LightLevelReport lightReport
    ) {
        return "entity{" + safeSummary(entityReport == null ? null : entityReport.summary())
            + "} resource{" + safeSummary(resourceReport == null ? null : resourceReport.summary())
            + "} terrain{" + safeSummary(terrainReport == null ? null : terrainReport.summary())
            + "} light{" + safeSummary(lightReport == null ? null : lightReport.summary()) + "}";
    }

    static String formatBiomeDetails(BiomeAnalysisReport report) {
        return safeSummary(report == null ? null : report.summary());
    }

    static String formatTimeWeatherDetails(
        String phase,
        WeatherForecastReport weatherReport,
        DangerLevelAssessment dangerAssessment,
        LightLevelReport lightReport
    ) {
        return "phase=" + (phase == null || phase.isBlank() ? "unknown" : phase)
            + " weather{" + safeSummary(weatherReport == null ? null : weatherReport.summary())
            + "} danger{" + safeSummary(dangerAssessment == null ? null : dangerAssessment.summary())
            + "} light{" + safeSummary(lightReport == null ? null : lightReport.summary()) + "}";
    }

    static String formatFeatureDetails(
        WaterBodyDetector waterBodyDetector,
        VillageDetector villageDetector,
        PortalStatusObserver portalStatusObserver,
        SpawnerDetector spawnerDetector
    ) {
        return "water=" + safeSummary(waterBodyDetector == null ? null : waterBodyDetector.summary())
            + ",village=" + safeSummary(villageDetector == null ? null : villageDetector.summary())
            + ",portal=" + safeSummary(portalStatusObserver == null ? null : portalStatusObserver.summary())
            + ",spawner=" + safeSummary(spawnerDetector == null ? null : spawnerDetector.summary());
    }

    static String formatAdvancedObservationDetails(
        BlockScanner blockScanner,
        EntityScanner entityScanner,
        StructureScanner structureScanner,
        ExplorationReport explorationReport,
        SummaryReport summaryReport
    ) {
        return "blocks=" + safeSummary(blockScanner == null ? null : blockScanner.summary())
            + ",entities=" + safeSummary(entityScanner == null ? null : entityScanner.summary())
            + ",structures=" + safeSummary(structureScanner == null ? null : structureScanner.summary())
            + ",exploration=" + safeSummary(explorationReport == null ? null : explorationReport.summary())
            + ",summary=" + safeSummary(summaryReport == null ? null : summaryReport.summary());
    }

    static String formatBiomeAdvancedDetails(BiomeScanner biomeScanner, EnvironmentReport environmentReport) {
        return "biome=" + safeSummary(biomeScanner == null ? null : biomeScanner.summary())
            + ",environment=" + safeSummary(environmentReport == null ? null : environmentReport.summary());
    }

    static String formatTimeAdvancedDetails(AltitudeScanner altitudeScanner, DepthScanner depthScanner, DailyReport dailyReport) {
        return "altitude=" + safeSummary(altitudeScanner == null ? null : altitudeScanner.summary())
            + ",depth=" + safeSummary(depthScanner == null ? null : depthScanner.summary())
            + ",daily=" + safeSummary(dailyReport == null ? null : dailyReport.summary());
    }

    static String formatWeatherAdvancedDetails(
        LightScanner lightScanner,
        TemperatureScanner temperatureScanner,
        HumidityScanner humidityScanner,
        SafetyReport safetyReport
    ) {
        return "light=" + safeSummary(lightScanner == null ? null : lightScanner.summary())
            + ",temperature=" + safeSummary(temperatureScanner == null ? null : temperatureScanner.summary())
            + ",humidity=" + safeSummary(humidityScanner == null ? null : humidityScanner.summary())
            + ",safety=" + safeSummary(safetyReport == null ? null : safetyReport.summary());
    }

    private static String safeSummary(String summary) {
        return summary == null || summary.isBlank() ? "none" : summary;
    }

    private static int dangerFromLightAndHostiles(LightLevelReport lightReport, int visibleHostiles) {
        int darkness = lightReport == null ? 0 : Math.max(0, 10 - lightReport.averageLight());
        return Math.max(0, Math.min(100, visibleHostiles * 18 + darkness * 6));
    }

    private static List<String> sampleNearbyBiomes(ServerWorld world, BlockPos center) {
        java.util.ArrayList<String> samples = new java.util.ArrayList<>();
        for (int dx = -8; dx <= 8; dx += 8) {
            for (int dz = -8; dz <= 8; dz += 8) {
                BlockPos samplePos = center.add(dx, 0, dz);
                samples.add(world.getBiome(samplePos).getKey().map(key -> key.getValue().getPath()).orElse("unknown"));
            }
        }
        return List.copyOf(samples);
    }

    private static List<String> sampleNearbyBlocks(CompanionEntity companion, int horizontalRadius, int verticalRadius) {
        if (!(companion != null && companion.getWorld() instanceof ServerWorld world)) {
            return List.of();
        }
        BlockPos center = companion.getBlockPos();
        java.util.ArrayList<String> blocks = new java.util.ArrayList<>();
        for (BlockPos pos : BlockPos.iterate(
            center.add(-horizontalRadius, -verticalRadius, -horizontalRadius),
            center.add(horizontalRadius, verticalRadius, horizontalRadius)
        )) {
            String blockId = Registries.BLOCK.getId(world.getBlockState(pos).getBlock()).getPath();
            if (!"air".equals(blockId) && !"cave_air".equals(blockId)) {
                blocks.add(blockId);
            }
        }
        return List.copyOf(blocks);
    }

    private static List<String> sampleNearbyResourceBlocks(CompanionEntity companion, String focusedBlockId) {
        java.util.ArrayList<String> blocks = new java.util.ArrayList<>();
        if (focusedBlockId != null && !focusedBlockId.isBlank()) {
            blocks.add(focusedBlockId);
        }
        if (!(companion != null && companion.getWorld() instanceof ServerWorld world)) {
            return List.copyOf(blocks);
        }
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -2, -4), center.add(4, 2, 4))) {
            String blockId = Registries.BLOCK.getId(world.getBlockState(pos).getBlock()).getPath();
            if (isScannableResource(blockId)) {
                blocks.add(blockId);
            }
        }
        return List.copyOf(blocks);
    }

    private static boolean isScannableResource(String blockId) {
        if (blockId == null || blockId.isBlank() || "air".equals(blockId) || "cave_air".equals(blockId)) {
            return false;
        }
        return blockId.endsWith("_ore")
            || blockId.contains("log")
            || blockId.contains("wood")
            || blockId.contains("stem")
            || blockId.contains("wheat")
            || blockId.contains("carrot")
            || blockId.contains("potato")
            || blockId.contains("beetroot")
            || blockId.contains("melon")
            || blockId.contains("pumpkin")
            || blockId.contains("cactus")
            || blockId.contains("water")
            || blockId.contains("lava")
            || blockId.contains("chest")
            || blockId.contains("barrel")
            || blockId.contains("furnace");
    }

    private static int countMatchingEntities(List<String> entityIds, String token) {
        if (entityIds == null || token == null || token.isBlank()) {
            return 0;
        }
        return (int) entityIds.stream()
            .map(ObservationAdapterSupport::normalizeToken)
            .filter(id -> id.contains(token))
            .count();
    }

    private static int countMatchingBlocks(List<String> blockIds, String token) {
        if (blockIds == null || token == null || token.isBlank()) {
            return 0;
        }
        return (int) blockIds.stream()
            .map(ObservationAdapterSupport::normalizeToken)
            .filter(id -> id.contains(token))
            .count();
    }

    private static boolean containsBlock(List<String> blockIds, String token) {
        return countMatchingBlocks(blockIds, token) > 0;
    }

    private static int countVillageWorkstations(List<String> blockIds) {
        if (blockIds == null || blockIds.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String blockId : blockIds) {
            String normalized = ObservationAdapterSupport.normalizeToken(blockId);
            if (normalized.contains("blast_furnace")
                || normalized.contains("smoker")
                || normalized.contains("composter")
                || normalized.contains("loom")
                || normalized.contains("cartography_table")
                || normalized.contains("smithing_table")
                || normalized.contains("barrel")
                || normalized.contains("lectern")
                || normalized.contains("stonecutter")
                || normalized.contains("grindstone")) {
                count++;
            }
        }
        return count;
    }

    private static PortalStatusObserver observeNearbyPortal(List<String> blockIds) {
        if (containsBlock(blockIds, "nether_portal")) {
            return PortalStatusObserver.observe("nether", true, false, false, true);
        }
        if (containsBlock(blockIds, "end_portal") || containsBlock(blockIds, "end_portal_frame")) {
            return PortalStatusObserver.observe("end", true, containsBlock(blockIds, "end_portal"), false, true);
        }
        return PortalStatusObserver.observe("none", false, false, false, true);
    }

    private static SpawnerDetector observeNearbySpawner(List<String> blockIds) {
        int count = countMatchingBlocks(blockIds, "spawner");
        return SpawnerDetector.detect(count > 0 ? "unknown" : "none", count, false, count);
    }

    private static List<Integer> sampleTerrainHeights(CompanionEntity companion) {
        if (!(companion != null && companion.getWorld() instanceof ServerWorld world)) {
            return List.of();
        }
        BlockPos center = companion.getBlockPos();
        java.util.ArrayList<Integer> heights = new java.util.ArrayList<>();
        for (int dx = -8; dx <= 8; dx += 4) {
            for (int dz = -8; dz <= 8; dz += 4) {
                heights.add(world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, center.getX() + dx, center.getZ() + dz));
            }
        }
        return List.copyOf(heights);
    }

    private static Map<BlockPos, Integer> sampleNearbyLight(CompanionEntity companion) {
        if (!(companion != null && companion.getWorld() instanceof ServerWorld world)) {
            return Map.of();
        }
        return new dev.aicompanion.mod.observation.scanner.LightLevelAnalyzer().sample(world, companion.getBlockPos(), 4);
    }

    private static int visibleHostileCount(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return 0;
        }
        return (int) companion.getWorld().getOtherEntities(
            companion,
            new Box(companion.getBlockPos()).expand(SURROUNDINGS_RANGE),
            entity -> entity.isAlive() && entity instanceof HostileEntity && companion.canSee(entity)
        ).size();
    }

    private static double nearestVisibleHostileDistance(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return Double.POSITIVE_INFINITY;
        }
        return companion.getWorld().getOtherEntities(
            companion,
            new Box(companion.getBlockPos()).expand(SURROUNDINGS_RANGE),
            entity -> entity.isAlive() && entity instanceof HostileEntity && companion.canSee(entity)
        ).stream()
            .mapToDouble(companion::distanceTo)
            .min()
            .orElse(Double.POSITIVE_INFINITY);
    }

    private static String timePhase(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        if (normalized < 1000L) {
            return "dawn";
        }
        if (normalized < 12000L) {
            return "day";
        }
        if (normalized < 13000L) {
            return "dusk";
        }
        return "night";
    }
}
