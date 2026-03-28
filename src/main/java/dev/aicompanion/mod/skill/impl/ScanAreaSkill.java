package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

import dev.aicompanion.mod.ai.CompanionPerceptionSystem;
import dev.aicompanion.mod.observation.ObservationBundle;
import dev.aicompanion.mod.observation.ObservationResult;
import dev.aicompanion.mod.observation.ObserverHub;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * 주변 환경 스캔 스킬.
 * Threat assessment, hostile clustering, spawner tracking, warden alert,
 * phantom risk, weather, nether hazards, ore priority, structure/portal detection,
 * boss mobs, status effects, light analysis, base security scan.
 */
public final class ScanAreaSkill implements Skill {
    private static final int MAX_BLOCK_SCAN = 1000;
    private static final int MAX_ENTITY_REPORT = 8;
    private static final int MAX_BLOCK_REPORT = 12;
    private static final double FOV_DEGREES = 120.0;
    private static final double VERTICAL_FOV_DEGREES = 60.0;

    private static final double SIGHT_BRIGHT = 24.0;
    private static final double SIGHT_DARK = 12.0;
    private static final double SIGHT_UNDERWATER = 8.0;
    private static final double SIGHT_NETHER = 16.0;
    private static final int DARK_THRESHOLD = 4;
    private static final double RAIN_SIGHT_PENALTY = 0.8;
    private static final double THUNDER_SIGHT_PENALTY = 0.7;
    private static final int LEAVES_BLOCK_THRESHOLD = 3;

    private static final long NIGHT_START = 13000L;
    private static final long NIGHT_END = 23000L;
    private static final int LOW_LIGHT_THRESHOLD = 7;
    private static final int CLUSTER_MIN_COUNT = 3;
    private static final double CLUSTER_RADIUS = 8.0;
    private static final long PHANTOM_INSOMNIA_THRESHOLD = 72000L;

    // Entity name translations (English → Korean)
    private static final Map<String, String> ENTITY_NAMES = Map.ofEntries(
        Map.entry("villager", "주민"), Map.entry("zombie", "좀비"), Map.entry("skeleton", "스켈레톤"),
        Map.entry("creeper", "크리퍼"), Map.entry("spider", "거미"), Map.entry("enderman", "엔더맨"),
        Map.entry("witch", "마녀"), Map.entry("pillager", "약탈자"),
        Map.entry("cow", "소"), Map.entry("pig", "돼지"), Map.entry("chicken", "닭"),
        Map.entry("sheep", "양"), Map.entry("horse", "말"), Map.entry("cat", "고양이"),
        Map.entry("wolf", "늑대"), Map.entry("rabbit", "토끼"), Map.entry("fox", "여우"),
        Map.entry("bee", "벌"), Map.entry("iron_golem", "철골렘"), Map.entry("snow_golem", "눈골렘"),
        Map.entry("bat", "박쥐"), Map.entry("squid", "오징어"), Map.entry("dolphin", "돌고래"),
        Map.entry("turtle", "거북이"), Map.entry("blaze", "블레이즈"), Map.entry("ghast", "가스트"),
        Map.entry("piglin", "피글린"), Map.entry("drowned", "드라운드"), Map.entry("phantom", "팬텀"),
        Map.entry("slime", "슬라임"), Map.entry("warden", "워든"), Map.entry("ender_dragon", "엔더드래곤"),
        Map.entry("wither", "위더")
    );

    private static String translateEntityName(String entityId) {
        return ENTITY_NAMES.getOrDefault(entityId, entityId);
    }

    private int radius;

    public ScanAreaSkill(int radius) {
        this.radius = Math.min(32, Math.max(1, radius > 0 ? radius : 16));
    }

    @Override
    public String name() { return "scan_area"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("scan_area")
            .controls(ControlLane.LOOK)
            .timeoutTicks(100)
            .preconditions(Precondition.lifecycleReady())
            .visibleInPrompt(true)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: read radius from ctx args and update instance field (avoid anti-pattern of new ScanAreaSkill)
        if (ctx != null && ctx.args().has("radius")) {
            int ctxRadius = ctx.args().get("radius").getAsInt();
            if (ctxRadius > 0 && ctxRadius != this.radius) {
                this.radius = Math.min(32, Math.max(1, ctxRadius));
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // === ObserverHub snapshot-first path ===
        String observerReport = tryObserverSnapshot(companion, serverWorld);
        if (observerReport != null) {
            ServerPlayerEntity snapshotOwner = companion.getOwnerPlayer();
            if (snapshotOwner != null) {
                try {
                    companion.getBrainV2().dialogueGenerator().enqueueSpeech(observerReport, companion);
                } catch (Exception e) {
                    dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[SPEECH-FALLBACK] scan observer report dropped: {}", observerReport);
                }
            }
            return SkillResult.success(observerReport);
        }

        // === Fallback: direct block/entity scanning ===
        Box box = companion.getBoundingBox().expand(this.radius);
        List<ScanEntry> entityEntries = new ArrayList<>();
        Map<String, Integer> entityCounts = new LinkedHashMap<>();
        int hostileCount = 0;
        int animalCount = 0;
        int itemCount = 0;
        int villagerCount = 0;
        BlockPos nearestHostilePos = null;
        double nearestHostileDist = Double.MAX_VALUE;
        List<BlockPos> hostilePositions = new ArrayList<>();
        boolean bossDetected = false;
        String bossType = "";

        double effectiveRange = getEffectiveSightRange(companion);

        for (Entity entity : serverWorld.getOtherEntities(companion, box, Entity::isAlive)) {
            if (entity instanceof ServerPlayerEntity) continue;

            String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
            double dist = companion.squaredDistanceTo(entity);
            int importance = entityImportance(entity);

            if (dist > effectiveRange * effectiveRange) continue;
            if (!isInFov(companion, entity.getPos())) continue;
            if (!hasLineOfSight(companion, entity.getBoundingBox().getCenter())) continue;

            entityCounts.merge(entityId, 1, Integer::sum);

            if (entity instanceof HostileEntity) {
                hostileCount++;
                hostilePositions.add(entity.getBlockPos().toImmutable());
                if (dist < nearestHostileDist) {
                    nearestHostileDist = dist;
                    nearestHostilePos = entity.getBlockPos();
                }
                if (isBossMob(entityId)) {
                    bossDetected = true;
                    bossType = entityId;
                }
            } else if (entity instanceof AnimalEntity) {
                animalCount++;
            } else if (entity instanceof ItemEntity) {
                itemCount++;
            } else if (entity instanceof VillagerEntity) {
                villagerCount++;
            }

            entityEntries.add(new ScanEntry(
                "entity:" + translateEntityName(entityId) + " dist=" + (int) Math.round(Math.sqrt(dist))
                    + " pos=(" + entity.getBlockX() + "," + entity.getBlockY() + "," + entity.getBlockZ() + ")",
                importance, dist));
        }

        // === Block scan ===
        List<ScanEntry> blockEntries = new ArrayList<>();
        int hazardCount = 0, containerCount = 0, workstationCount = 0, oreCount = 0;
        int spawnerCount = 0, portalCount = 0, scanned = 0;
        int verticalRadius = Math.min(6, this.radius);
        List<String> chestContents = new ArrayList<>();
        int darkSpotCount = 0, spawnableCount = 0;
        int sculkSensorCount = 0, sculkShriekerCount = 0, lavaBlockCount = 0;
        String portalType = "";
        Map<String, Integer> oreCounts = new LinkedHashMap<>();

        for (BlockPos pos : BlockPos.iterateOutwards(companion.getBlockPos(), this.radius, verticalRadius, this.radius)) {
            if (scanned >= MAX_BLOCK_SCAN) break;
            scanned++;
            if (!serverWorld.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) continue;

            BlockState state = serverWorld.getBlockState(pos);
            if (state.isAir()) {
                int blockLight = serverWorld.getLightLevel(LightType.BLOCK, pos);
                if (blockLight < LOW_LIGHT_THRESHOLD) {
                    darkSpotCount++;
                    if (serverWorld.getBlockState(pos.down()).blocksMovement()) spawnableCount++;
                }
                continue;
            }

            Block block = state.getBlock();
            double dist = companion.getBlockPos().getSquaredDistance(pos);
            String blockId = Registries.BLOCK.getId(block).getPath();

            if (state.isOf(Blocks.SCULK_SENSOR)) sculkSensorCount++;
            else if (state.isOf(Blocks.SCULK_SHRIEKER)) sculkShriekerCount++;
            if (state.isOf(Blocks.LAVA)) lavaBlockCount++;

            if (isHazard(state)) {
                hazardCount++;
                blockEntries.add(new ScanEntry("[HAZARD] " + blockId + " pos=(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")", 90, dist));
                continue;
            }
            if (isContainer(state)) {
                containerCount++;
                blockEntries.add(new ScanEntry("[CONTAINER] " + blockId + " pos=(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")", blockImportance(block), dist));
                if (block instanceof ChestBlock) readChestContents(serverWorld, pos, chestContents);
                continue;
            }
            if (isWorkstation(state)) {
                workstationCount++;
                blockEntries.add(new ScanEntry("[WORKSTATION] " + blockId + " pos=(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")", blockImportance(block), dist));
                continue;
            }
            if (isOre(block)) {
                oreCount++;
                oreCounts.merge(blockId, 1, Integer::sum);
                blockEntries.add(new ScanEntry("[ORE] " + blockId + " pos=(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")", blockImportance(block), dist));
                continue;
            }
            if (state.isOf(Blocks.NETHER_PORTAL)) {
                portalCount++; portalType = "nether";
                blockEntries.add(new ScanEntry("[PORTAL] nether pos=(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")", 80, dist));
                continue;
            }
            if (state.isOf(Blocks.END_PORTAL_FRAME)) {
                portalCount++; portalType = "end";
                blockEntries.add(new ScanEntry("[PORTAL] end pos=(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")", 80, dist));
                continue;
            }
            if (state.isOf(Blocks.SPAWNER)) {
                spawnerCount++;
                blockEntries.add(new ScanEntry("[SPAWNER] pos=(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")", 100, dist));
                continue;
            }
            if (isNotableBlock(state)) {
                blockEntries.add(new ScanEntry("[NOTABLE] " + blockId + " pos=(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")", blockImportance(block), dist));
            }
        }

        Comparator<ScanEntry> order = Comparator.comparingInt(ScanEntry::importance).reversed().thenComparingDouble(ScanEntry::distance);
        entityEntries.sort(order);
        blockEntries.sort(order);

        // === Threat assessment ===
        long timeOfDay = serverWorld.getTimeOfDay() % 24000;
        boolean isNight = timeOfDay >= NIGHT_START && timeOfDay < NIGHT_END;
        int lightLevel = serverWorld.getLightLevel(companion.getBlockPos());
        boolean lowLight = lightLevel < LOW_LIGHT_THRESHOLD;
        int threatScore = 0;
        if (isNight) threatScore += 28;
        if (lowLight) threatScore += 42;
        threatScore += Math.min(20, hostileCount * 4);
        if (spawnerCount > 0) threatScore += Math.min(18, spawnerCount * 12);
        if (sculkShriekerCount > 0) threatScore += Math.min(55, sculkShriekerCount * 22 + sculkSensorCount * 9);
        threatScore = Math.max(0, Math.min(100, threatScore));
        String threatLevel = threatScore >= 70 ? "DANGER" : threatScore >= 35 ? "CAUTION" : "SAFE";

        // === Hostile clustering ===
        String clusterInfo = hostilePositions.size() >= CLUSTER_MIN_COUNT ? analyzeHostileClusters(hostilePositions) : "";

        // === Weather ===
        String weatherInfo = serverWorld.isThundering() ? "thunder" : serverWorld.isRaining() ? "rain" : "clear";

        // === Nether hazards ===
        boolean inNether = serverWorld.getRegistryKey().getValue().getPath().contains("nether");
        String netherHazards = "";
        if (inNether) {
            List<String> hazards = new ArrayList<>();
            if (lavaBlockCount > 0) hazards.add("lava(" + lavaBlockCount + ")");
            long ghastCount = serverWorld.getOtherEntities(companion, box,
                e -> e.isAlive() && Registries.ENTITY_TYPE.getId(e.getType()).getPath().contains("ghast")).size();
            if (ghastCount > 0) hazards.add("ghast(" + ghastCount + ")");
            String biomeId = serverWorld.getBiome(companion.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("");
            if (biomeId.contains("soul_sand_valley")) hazards.add("soul_sand");
            if (!hazards.isEmpty()) netherHazards = String.join(",", hazards);
        }

        // === Phantom risk ===
        String phantomRisk = "";
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && isNight) {
            long insomniaTicks = owner.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_REST));
            if (insomniaTicks > PHANTOM_INSOMNIA_THRESHOLD / 2) {
                boolean skyExposed = serverWorld.isSkyVisible(companion.getBlockPos());
                int sev = (int) Math.round(Math.min(1.0, insomniaTicks / (double) PHANTOM_INSOMNIA_THRESHOLD) * 100.0);
                if (skyExposed) sev += 10;
                phantomRisk = "risk=" + Math.min(100, sev) + "%";
            }
        }

        // === Status effects ===
        List<String> activeEffects = new ArrayList<>();
        for (StatusEffectInstance effect : companion.getStatusEffects()) {
            String effectId = Registries.STATUS_EFFECT.getId(effect.getEffectType().value()).getPath();
            activeEffects.add(effectId + "(lv" + (effect.getAmplifier() + 1) + ",t=" + (effect.getDuration() / 20) + "s)");
        }

        // === Ore priority ===
        String orePriority = "";
        if (oreCounts.containsKey("diamond_ore") || oreCounts.containsKey("deepslate_diamond_ore")) orePriority = "diamond";
        else if (oreCounts.containsKey("ancient_debris")) orePriority = "ancient_debris";
        else if (oreCounts.containsKey("emerald_ore") || oreCounts.containsKey("deepslate_emerald_ore")) orePriority = "emerald";
        else if (oreCounts.containsKey("gold_ore") || oreCounts.containsKey("deepslate_gold_ore")) orePriority = "gold";

        // === Light analysis ===
        int darkPercent = scanned > 0 ? (darkSpotCount * 100) / scanned : 0;
        String spawnRisk = darkPercent >= 50 ? "high" : (darkPercent >= 20 ? "medium" : "low");

        // === Build report ===
        StringBuilder report = new StringBuilder();
        report.append("=== ").append(this.radius).append("블록 스캔 ===\n");
        report.append("[요약] 적대몹 ").append(hostileCount).append(", 동물 ").append(animalCount)
            .append(", 아이템 ").append(itemCount).append(", 위험 ").append(hazardCount)
            .append(", 컨테이너 ").append(containerCount).append(", 작업대 ").append(workstationCount)
            .append(", 광석 ").append(oreCount);
        if (villagerCount > 0) report.append(", 주민 ").append(villagerCount);
        report.append("\n");

        report.append("[위협] ").append(threatLevel).append(" (score=").append(threatScore)
            .append(", ").append(isNight ? "밤" : "낮").append(", 조명=").append(lightLevel)
            .append(", 날씨=").append(weatherInfo).append(")\n");

        if (nearestHostilePos != null) {
            report.append("[경고] 가장 가까운 적: (").append(nearestHostilePos.getX()).append(",")
                .append(nearestHostilePos.getY()).append(",").append(nearestHostilePos.getZ())
                .append(") 거리=").append((int) Math.round(Math.sqrt(nearestHostileDist))).append("\n");
        }
        if (bossDetected) report.append("[보스] ").append(translateEntityName(bossType)).append(" 감지!\n");
        if (!clusterInfo.isEmpty()) report.append("[군집] ").append(clusterInfo).append("\n");
        if (spawnerCount > 0) report.append("[스포너] ").append(spawnerCount).append("개\n");
        if (portalCount > 0) report.append("[포탈] ").append(portalType).append(" ").append(portalCount).append("개\n");
        if (sculkSensorCount > 0 || sculkShriekerCount > 0) {
            report.append("[워든] ").append(sculkShriekerCount > 0 ? "위험" : "주의")
                .append(" (센서=").append(sculkSensorCount).append(", 비명=").append(sculkShriekerCount).append(")\n");
        }
        if (!phantomRisk.isEmpty()) report.append("[팬텀] ").append(phantomRisk).append("\n");
        if (!netherHazards.isEmpty()) report.append("[네더] ").append(netherHazards).append("\n");
        if (!orePriority.isEmpty()) report.append("[광석] 우선순위: ").append(orePriority).append("\n");
        if (darkPercent > 0) report.append("[조명] 어두운영역 ").append(darkPercent).append("%, 스폰가능 ").append(spawnableCount).append("곳, 위험=").append(spawnRisk).append("\n");
        if (!activeEffects.isEmpty()) report.append("[상태] ").append(String.join(", ", activeEffects)).append("\n");

        if (!entityCounts.isEmpty()) {
            report.append("[엔티티] ");
            entityCounts.forEach((name, count) -> report.append(translateEntityName(name)).append(" ").append(count).append("마리, "));
            report.setLength(report.length() - 2);
            report.append("\n");
        }

        int entityReported = 0;
        for (ScanEntry entry : entityEntries) {
            if (entityReported++ >= MAX_ENTITY_REPORT) break;
            report.append("  ").append(entry.text()).append("\n");
        }
        int blockReported = 0;
        for (ScanEntry entry : blockEntries) {
            if (blockReported++ >= MAX_BLOCK_REPORT) break;
            report.append("  ").append(entry.text()).append("\n");
        }
        if (!chestContents.isEmpty()) {
            report.append("[상자 내용물]\n");
            for (String line : chestContents) report.append("  ").append(line).append("\n");
        }

        // === Environment context from CompanionPerceptionSystem ===
        appendEnvironmentContext(report, companion, serverWorld);

        String reportStr = report.toString().trim();
        if (owner != null) {
            try {
                companion.getBrainV2().dialogueGenerator().enqueueSpeech(reportStr, companion);
            } catch (Exception e) {
                // Fallback for V2 not ready
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[SPEECH-FALLBACK] scan report dropped: {}", reportStr);
            }
        }
        return SkillResult.success(reportStr);
    }

    /**
     * Tries to build a scan report from ObserverHub cached data.
     * Returns null if observer data is stale or insufficient.
     */
    private String tryObserverSnapshot(CompanionEntity companion, ServerWorld serverWorld) {
        try {
            ObserverHub hub = companion.getBrainV2().observerHub();
            if (hub == null) return null;

            Map<String, ObservationBundle> snapshot = hub.freshSnapshot();
            if (snapshot.isEmpty()) return null;

            // Check sufficiency: we need at least threat + resource or structure data
            boolean hasThreatData = snapshot.containsKey("threat") && !snapshot.get("threat").results().isEmpty();
            boolean hasResourceData = snapshot.containsKey("resource") && !snapshot.get("resource").results().isEmpty();
            boolean hasStructureData = snapshot.containsKey("structure") && !snapshot.get("structure").results().isEmpty();
            boolean hasAnimalData = snapshot.containsKey("animal") && !snapshot.get("animal").results().isEmpty();

            // Check freshness: if oldest data is more than 200 ticks old, fall back
            long worldTick = serverWorld.getServer().getTicks();
            for (ObservationBundle bundle : snapshot.values()) {
                if (bundle.producedAtTick() > 0 && worldTick - bundle.producedAtTick() > 200) {
                    return null; // Stale data, fall back to direct scanning
                }
            }

            // Need at least 2 categories of data to be useful
            int categories = 0;
            if (hasThreatData) categories++;
            if (hasResourceData) categories++;
            if (hasStructureData) categories++;
            if (hasAnimalData) categories++;
            if (categories < 2) return null;

            // Build report from observer data
            StringBuilder report = new StringBuilder();
            report.append("=== ").append(this.radius).append("블록 스캔 (관측) ===\n");

            List<ObservationResult> threats = hub.getTopThreats(5);
            List<ObservationResult> resources = hub.getTopResources(5);

            report.append("[위협] ");
            if (threats.isEmpty()) {
                report.append("SAFE\n");
            } else {
                report.append(threats.size() >= 3 ? "DANGER" : "CAUTION");
                report.append(" (").append(threats.size()).append("개)\n");
                for (ObservationResult t : threats) {
                    report.append("  ").append(t.description()).append("\n");
                }
            }

            if (!resources.isEmpty()) {
                report.append("[자원] ").append(resources.size()).append("개\n");
                for (ObservationResult r : resources) {
                    report.append("  ").append(r.description()).append("\n");
                }
            }

            // Include structure data
            if (hasStructureData) {
                ObservationBundle structBundle = snapshot.get("structure");
                report.append("[구조물] ").append(structBundle.results().size()).append("개\n");
                for (ObservationResult s : structBundle.results()) {
                    report.append("  ").append(s.description()).append("\n");
                }
            }

            // Include animal data
            if (hasAnimalData) {
                ObservationBundle animalBundle = snapshot.get("animal");
                report.append("[동물] ").append(animalBundle.results().size()).append("마리\n");
                for (ObservationResult a : animalBundle.results()) {
                    report.append("  ").append(a.description()).append("\n");
                }
            }

            // Include portal data if available
            ObservationBundle portalBundle = snapshot.get("portal");
            if (portalBundle != null && !portalBundle.results().isEmpty()) {
                report.append("[포탈] ").append(portalBundle.results().size()).append("개\n");
                for (ObservationResult p : portalBundle.results()) {
                    report.append("  ").append(p.description()).append("\n");
                }
            }

            // Include light data if available
            ObservationBundle lightBundle = snapshot.get("light");
            if (lightBundle != null && !lightBundle.results().isEmpty()) {
                for (ObservationResult l : lightBundle.results()) {
                    report.append("[조명] ").append(l.description()).append("\n");
                }
            }

            // === Environment context from CompanionPerceptionSystem ===
            appendEnvironmentContext(report, companion, serverWorld);

            return report.toString().trim();
        } catch (Exception e) {
            // Any failure falls back to direct scanning
            return null;
        }
    }

    /**
     * Appends rich environment context from CompanionPerceptionSystem:
     * biome, altitude, light level, weather, time, temperature, hazards.
     */
    private void appendEnvironmentContext(StringBuilder report, CompanionEntity companion, ServerWorld serverWorld) {
        try {
            List<String> envStatuses = CompanionPerceptionSystem.collectEnvironmentStatuses(companion);
            if (envStatuses.isEmpty()) return;

            String biome = "";
            String altitude = "";
            String light = "";
            String weather = "";
            String time = "";
            String temperature = "";
            boolean hazardNearby = false;

            for (String status : envStatuses) {
                if (status.startsWith("env:biome:")) biome = status.substring("env:biome:".length());
                else if (status.startsWith("env:altitude:")) altitude = status.substring("env:altitude:".length());
                else if (status.startsWith("env:light:")) light = status.substring("env:light:".length());
                else if (status.startsWith("env:weather:")) weather = status.substring("env:weather:".length());
                else if (status.startsWith("env:time:")) time = status.substring("env:time:".length());
                else if (status.startsWith("env:temperature:")) temperature = status.substring("env:temperature:".length());
                else if (status.startsWith("env:hazard:")) hazardNearby = true;
            }

            report.append("[환경] 바이옴=").append(biome.isBlank() ? "unknown" : biome);
            report.append(", 고도=").append(altitude.isBlank() ? "normal" : altitude);
            report.append(", 밝기=").append(light.isBlank() ? "bright" : light);
            report.append(", 시간=").append(time.isBlank() ? "?" : time);
            if (!temperature.isBlank()) report.append(", 온도=").append(temperature).append("℃");
            if (hazardNearby) report.append(", 근접위험=true");
            report.append("\n");

            // Owner distance and direction
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner != null) {
                double dist = companion.distanceTo(owner);
                String dir = directionTo(companion.getPos(), owner.getPos());
                report.append("[주인] 거리=").append((int) dist).append("블록, 방향=").append(dir).append("\n");
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[ScanAreaSkill] Swallowed exception", e); // Non-critical, skip on failure
        }
    }

    /** Returns a cardinal direction string from 'from' to 'to'. */
    private static String directionTo(Vec3d from, Vec3d to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double angle = Math.toDegrees(Math.atan2(-dx, dz));
        if (angle < 0) angle += 360;
        if (angle < 22.5 || angle >= 337.5) return "north";
        if (angle < 67.5) return "northeast";
        if (angle < 112.5) return "east";
        if (angle < 157.5) return "southeast";
        if (angle < 202.5) return "south";
        if (angle < 247.5) return "southwest";
        if (angle < 292.5) return "west";
        return "northwest";
    }

    private boolean isBossMob(String entityId) {
        return entityId.contains("warden") || entityId.contains("ender_dragon")
            || entityId.contains("wither") || entityId.contains("elder_guardian")
            || entityId.contains("ravager");
    }

    private String analyzeHostileClusters(List<BlockPos> positions) {
        List<BlockPos> members = new ArrayList<>();
        members.add(positions.get(0));
        for (int i = 1; i < positions.size(); i++) {
            BlockPos pos = positions.get(i);
            for (BlockPos member : new ArrayList<>(members)) {
                if (member.isWithinDistance(pos, CLUSTER_RADIUS)) {
                    members.add(pos);
                    break;
                }
            }
        }
        if (members.size() < CLUSTER_MIN_COUNT) return "";
        double avgX = members.stream().mapToDouble(BlockPos::getX).average().orElse(0);
        double avgZ = members.stream().mapToDouble(BlockPos::getZ).average().orElse(0);
        double spread = members.stream().mapToDouble(p -> Math.sqrt(p.getSquaredDistance(BlockPos.ofFloored(avgX, p.getY(), avgZ)))).average().orElse(0);
        String tl = (members.size() >= 6 && spread <= 4.0) ? "HIGH" : (members.size() >= 3 && spread <= 8.0) ? "MEDIUM" : "LOW";
        return "count=" + members.size() + " center=(" + (int) avgX + "," + (int) avgZ + ") threat=" + tl;
    }

    private int entityImportance(Entity entity) {
        if (entity instanceof HostileEntity) {
            return isBossMob(Registries.ENTITY_TYPE.getId(entity.getType()).getPath()) ? 120 : 100;
        }
        if (entity instanceof VillagerEntity) return 45;
        if (entity instanceof AnimalEntity) return 50;
        if (entity instanceof ItemEntity) return 35;
        if (entity instanceof MerchantEntity) return 40;
        return 20;
    }

    private int blockImportance(Block block) {
        if (block == Blocks.SPAWNER || block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE || block == Blocks.ANCIENT_DEBRIS) return 100;
        if (block instanceof ChestBlock || block == Blocks.BARREL) return 85;
        if (block == Blocks.NETHER_PORTAL || block == Blocks.END_PORTAL_FRAME) return 80;
        if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) return 75;
        if (block == Blocks.CRAFTING_TABLE || block == Blocks.FURNACE || block == Blocks.BLAST_FURNACE || block == Blocks.SMOKER) return 60;
        if (block == Blocks.CAMPFIRE) return 40;
        return 30;
    }

    private boolean isInFov(CompanionEntity companion, Vec3d targetPos) {
        Vec3d eyePos = companion.getEyePos();
        Vec3d delta = targetPos.subtract(eyePos);
        double horizontalDist = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (horizontalDist < 0.001) return true;
        double targetYaw = Math.toDegrees(Math.atan2(-delta.x, delta.z));
        double yawDiff = Math.abs(MathHelper.wrapDegrees((float) (targetYaw - companion.getHeadYaw())));
        if (yawDiff > FOV_DEGREES * 0.5) return false;
        double targetPitch = -Math.toDegrees(Math.atan2(delta.y, Math.max(0.0001, horizontalDist)));
        double pitchDiff = Math.abs(MathHelper.wrapDegrees((float) (targetPitch - companion.getPitch())));
        return pitchDiff <= VERTICAL_FOV_DEGREES;
    }

    private boolean hasLineOfSight(CompanionEntity companion, Vec3d target) {
        Vec3d start = companion.getEyePos();
        double maxDist = getEffectiveSightRange(companion);
        double dist = start.distanceTo(target);
        if (dist > maxDist) return false;
        World world = companion.getWorld();
        int steps = Math.max(4, (int) Math.ceil(dist * 4.0));
        int leavesHits = 0;
        BlockPos targetPos = BlockPos.ofFloored(target);
        for (int i = 1; i < steps; i++) {
            Vec3d sample = start.lerp(target, i / (double) steps);
            BlockPos samplePos = BlockPos.ofFloored(sample);
            if (samplePos.equals(targetPos) || samplePos.equals(companion.getBlockPos())) continue;
            BlockState state = world.getBlockState(samplePos);
            if (state.isAir()) continue;
            if (isTransparentSightBlock(state)) continue;
            if (state.getBlock() instanceof LeavesBlock) { leavesHits++; if (leavesHits < LEAVES_BLOCK_THRESHOLD) continue; return false; }
            if (canSeeOverPartialBlock(world, samplePos, state, sample)) continue;
            return false;
        }
        return true;
    }

    private boolean isTransparentSightBlock(BlockState state) {
        Block block = state.getBlock();
        return block instanceof PaneBlock
            || (block instanceof DoorBlock && state.get(DoorBlock.OPEN))
            || (block instanceof TrapdoorBlock && state.get(TrapdoorBlock.OPEN))
            || (block instanceof FenceGateBlock && state.get(FenceGateBlock.OPEN))
            || state.isOf(Blocks.GLASS) || state.isOf(Blocks.GLASS_PANE) || state.isOf(Blocks.TINTED_GLASS)
            || state.isOf(Blocks.IRON_BARS) || state.isOf(Blocks.WATER) || state.isOf(Blocks.LADDER) || state.isOf(Blocks.VINE);
    }

    private boolean canSeeOverPartialBlock(World world, BlockPos samplePos, BlockState state, Vec3d sample) {
        if (!(state.getBlock() instanceof SlabBlock) && !(state.getBlock() instanceof StairsBlock)) return false;
        VoxelShape shape = state.getOutlineShape(world, samplePos);
        if (shape.isEmpty()) return true;
        return (sample.y - samplePos.getY()) > shape.getMax(Direction.Axis.Y);
    }

    private double getEffectiveSightRange(CompanionEntity companion) {
        World world = companion.getWorld();
        double baseRange = SIGHT_BRIGHT;
        if (companion.isSubmergedInWater()) baseRange = SIGHT_UNDERWATER;
        else if (world.getRegistryKey().getValue().getPath().contains("nether")) baseRange = SIGHT_NETHER;
        else if (world.getLightLevel(companion.getBlockPos()) <= DARK_THRESHOLD || world.isNight()) baseRange = SIGHT_DARK;
        if (companion.hasStatusEffect(StatusEffects.NIGHT_VISION)) baseRange = SIGHT_BRIGHT;
        if (world.isThundering()) baseRange *= THUNDER_SIGHT_PENALTY;
        else if (world.isRaining()) baseRange *= RAIN_SIGHT_PENALTY;
        return Math.max(4.0, baseRange);
    }

    private boolean isHazard(BlockState state) {
        return state.isOf(Blocks.LAVA) || state.isOf(Blocks.FIRE) || state.isOf(Blocks.CAMPFIRE) || state.isOf(Blocks.SOUL_CAMPFIRE)
            || state.isOf(Blocks.CACTUS) || state.isOf(Blocks.SWEET_BERRY_BUSH) || state.isOf(Blocks.POWDER_SNOW)
            || state.isOf(Blocks.TNT) || state.isOf(Blocks.TRIPWIRE);
    }

    private boolean isContainer(BlockState state) {
        Block block = state.getBlock();
        return block instanceof ChestBlock || state.isOf(Blocks.BARREL) || state.isOf(Blocks.HOPPER) || state.isOf(Blocks.DISPENSER) || state.isOf(Blocks.DROPPER);
    }

    private boolean isWorkstation(BlockState state) {
        return state.isOf(Blocks.CRAFTING_TABLE) || state.isOf(Blocks.FURNACE) || state.isOf(Blocks.BLAST_FURNACE) || state.isOf(Blocks.SMOKER)
            || state.isOf(Blocks.SMITHING_TABLE) || state.isOf(Blocks.STONECUTTER) || state.isOf(Blocks.GRINDSTONE) || state.isOf(Blocks.LOOM)
            || state.isOf(Blocks.CARTOGRAPHY_TABLE) || state.isOf(Blocks.BREWING_STAND) || state.isOf(Blocks.ENCHANTING_TABLE)
            || state.isOf(Blocks.ANVIL) || state.isOf(Blocks.CHIPPED_ANVIL) || state.isOf(Blocks.DAMAGED_ANVIL);
    }

    private boolean isOre(Block block) {
        return block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE
            || block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE
            || block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE
            || block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE
            || block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE
            || block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE
            || block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE
            || block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE
            || block == Blocks.ANCIENT_DEBRIS;
    }

    private boolean isNotableBlock(BlockState state) {
        return state.isOf(Blocks.SPAWNER) || state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.END_PORTAL_FRAME)
            || state.isOf(Blocks.CAMPFIRE) || state.isOf(Blocks.BELL)
            || state.isOf(Blocks.NETHER_BRICKS) || state.isOf(Blocks.CHISELED_SANDSTONE);
    }

    private void readChestContents(ServerWorld world, BlockPos pos, List<String> lines) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof Inventory inv)) return;
        for (int slot = 0; slot < inv.size(); slot++) {
            ItemStack stack = inv.getStack(slot);
            if (stack.isEmpty()) continue;
            lines.add(Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase(Locale.ROOT) + " x" + stack.getCount()
                + " (pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")");
        }
    }

    private record ScanEntry(String text, int importance, double distance) {}

    // ═══════════════════════════════════════════════════════════════════════
    // Ported from gather/ package: dimension-specific scanning, ore detection,
    // biome detection, animal census, pen detection
    // ═══════════════════════════════════════════════════════════════════════

    /** Detect biome category at the given position. (from BiomeDetector) */
    public static String detectBiomeCategory(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) return "other";
        String biomePath = world.getBiome(pos)
            .getKey()
            .map(key -> key.getValue().getPath())
            .orElse("")
            .toLowerCase(Locale.ROOT);
        if (biomePath.contains("nether") || biomePath.contains("basalt") || biomePath.contains("crimson") || biomePath.contains("warped")) return "nether";
        if (biomePath.contains("desert") || biomePath.contains("badlands")) return "desert";
        if (biomePath.contains("jungle") || biomePath.contains("bamboo")) return "jungle";
        if (biomePath.contains("ocean") || biomePath.contains("river") || biomePath.contains("beach")) return "ocean";
        if (biomePath.contains("snow") || biomePath.contains("frozen") || biomePath.contains("ice") || biomePath.contains("grove")) return "snow";
        if (biomePath.contains("cave") || pos.getY() < 40) return "cave";
        if (biomePath.contains("plains") || biomePath.contains("meadow")) return "plains";
        return "other";
    }

    /** Scan for ores in a radius. (from MiningOreDetector) */
    public static String scanOresInRadius(ServerWorld world, BlockPos center, String query, int scanRadius) {
        if (world == null || center == null) return "ore_scan:matches=0";
        String normalizedQuery = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        int safeRadius = Math.max(1, Math.min(scanRadius, 16));
        int matches = 0;
        int exposed = 0;
        BlockPos nearest = null;
        int nearestDistance = Integer.MAX_VALUE;
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dy = -safeRadius; dy <= safeRadius; dy++) {
                for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                    BlockPos samplePos = center.add(dx, dy, dz);
                    BlockState sampleState = world.getBlockState(samplePos);
                    if (!matchesOreQuery(sampleState, normalizedQuery)) continue;
                    matches++;
                    if (isOreExposed(world, samplePos)) exposed++;
                    int distance = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (distance < nearestDistance) { nearestDistance = distance; nearest = samplePos.toImmutable(); }
                }
            }
        }
        String nearestStr = nearest == null ? "-" : nearest.getX() + "," + nearest.getY() + "," + nearest.getZ();
        return "ore_scan:matches=" + matches + ":exposed=" + exposed + ":nearest=" + nearestStr;
    }

    private static boolean matchesOreQuery(BlockState state, String query) {
        if (state == null || state.isAir()) return false;
        String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
        if (query.isEmpty()) return blockId.contains("ore") || blockId.contains("debris");
        return switch (query) {
            case "diamond" -> blockId.contains("diamond_ore");
            case "netherite" -> blockId.contains("ancient_debris");
            case "redstone" -> blockId.contains("redstone_ore");
            case "iron" -> blockId.contains("iron_ore");
            case "gold" -> blockId.contains("gold_ore");
            case "coal" -> blockId.contains("coal_ore");
            case "lapis" -> blockId.contains("lapis_ore");
            case "emerald" -> blockId.contains("emerald_ore");
            case "copper" -> blockId.contains("copper_ore");
            case "quartz" -> blockId.contains("quartz_ore");
            default -> blockId.contains(query);
        };
    }

    private static boolean isOreExposed(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos.north()).isAir() || world.getBlockState(pos.south()).isAir()
            || world.getBlockState(pos.east()).isAir() || world.getBlockState(pos.west()).isAir()
            || world.getBlockState(pos.up()).isAir() || world.getBlockState(pos.down()).isAir();
    }

    /** Scan for nether resources. (from NetherResourceCollector) */
    public static String scanNetherResourcesInArea(ServerWorld world, BlockPos center, String resource) {
        if (world == null || center == null) return "nether_scan:0";
        if (world.getRegistryKey() != net.minecraft.world.World.NETHER) return "nether_scan:wrong_dimension";
        String target = resource == null ? "nether_quartz" : resource.toLowerCase(Locale.ROOT);
        int found = 0;
        for (int dx = -16; dx <= 16; dx += 3) {
            for (int dy = -16; dy <= 16; dy += 3) {
                for (int dz = -16; dz <= 16; dz += 3) {
                    BlockState state = world.getBlockState(center.add(dx, dy, dz));
                    if (matchesNetherRes(state, target)) found++;
                }
            }
        }
        return "nether_scan:resource=" + target + ":found=" + found;
    }

    private static boolean matchesNetherRes(BlockState state, String resource) {
        return switch (resource) {
            case "ancient_debris" -> state.isOf(Blocks.ANCIENT_DEBRIS);
            case "nether_quartz", "quartz" -> state.isOf(Blocks.NETHER_QUARTZ_ORE);
            case "glowstone" -> state.isOf(Blocks.GLOWSTONE);
            case "soul_sand" -> state.isOf(Blocks.SOUL_SAND);
            case "nether_gold_ore" -> state.isOf(Blocks.NETHER_GOLD_ORE);
            case "crying_obsidian" -> state.isOf(Blocks.CRYING_OBSIDIAN);
            case "blackstone" -> state.isOf(Blocks.BLACKSTONE);
            default -> false;
        };
    }

    /** Check lava proximity (nether safety). (from NetherResourceCollector) */
    public static boolean isNearLavaBlock(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) return false;
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -2; dy <= 2; dy++)
                for (int dz = -2; dz <= 2; dz++)
                    if (world.getBlockState(pos.add(dx, dy, dz)).isOf(Blocks.LAVA)) return true;
        return false;
    }

    /** Scan for ocean resources. (from OceanResourceCollector) */
    public static String scanOceanResourcesInArea(ServerWorld world, BlockPos center, String resource) {
        if (world == null || center == null) return "ocean_scan:0";
        String target = resource == null ? "kelp" : resource.toLowerCase(Locale.ROOT);
        int found = 0;
        for (int dx = -16; dx <= 16; dx += 3) {
            for (int dy = -16; dy <= 4; dy += 3) {
                for (int dz = -16; dz <= 16; dz += 3) {
                    BlockState state = world.getBlockState(center.add(dx, dy, dz));
                    if (matchesOceanRes(state, target)) found++;
                }
            }
        }
        return "ocean_scan:resource=" + target + ":found=" + found;
    }

    private static boolean matchesOceanRes(BlockState state, String resource) {
        return switch (resource) {
            case "kelp" -> state.isOf(Blocks.KELP) || state.isOf(Blocks.KELP_PLANT);
            case "sea_pickle" -> state.isOf(Blocks.SEA_PICKLE);
            case "prismarine" -> state.isOf(Blocks.PRISMARINE);
            case "sea_lantern" -> state.isOf(Blocks.SEA_LANTERN);
            case "sponge" -> state.isOf(Blocks.SPONGE) || state.isOf(Blocks.WET_SPONGE);
            default -> false;
        };
    }

    /** Measure water depth from a surface position. (from OceanResourceCollector) */
    public static int measureWaterColumnDepth(ServerWorld world, BlockPos surface) {
        if (world == null || surface == null) return 0;
        int depth = 0;
        BlockPos pos = surface;
        while (depth < 64 && world.getBlockState(pos).isOf(Blocks.WATER)) { depth++; pos = pos.down(); }
        return depth;
    }

    /** Scan for end resources. (from EndResourceCollector) */
    public static String scanEndResourcesInArea(ServerWorld world, BlockPos center, String resource) {
        if (world == null || center == null) return "end_scan:0";
        if (world.getRegistryKey() != net.minecraft.world.World.END) return "end_scan:wrong_dimension";
        String target = resource == null ? "end_stone" : resource.toLowerCase(Locale.ROOT);
        int found = 0;
        for (int dx = -16; dx <= 16; dx += 3) {
            for (int dy = -16; dy <= 16; dy += 3) {
                for (int dz = -16; dz <= 16; dz += 3) {
                    BlockState state = world.getBlockState(center.add(dx, dy, dz));
                    if (matchesEndRes(state, target)) found++;
                }
            }
        }
        return "end_scan:resource=" + target + ":found=" + found;
    }

    private static boolean matchesEndRes(BlockState state, String resource) {
        return switch (resource) {
            case "end_stone" -> state.isOf(Blocks.END_STONE);
            case "chorus_fruit", "chorus_plant" -> state.isOf(Blocks.CHORUS_PLANT) || state.isOf(Blocks.CHORUS_FLOWER);
            case "purpur_block" -> state.isOf(Blocks.PURPUR_BLOCK);
            case "end_rod" -> state.isOf(Blocks.END_ROD);
            default -> false;
        };
    }

    /** Scan underground features. (from UndergroundResourceMapper) */
    public static String scanUndergroundArea(ServerWorld world, BlockPos center) {
        if (world == null || center == null) return "underground:error";
        int caves = 0, ores = 0, spawners = 0;
        for (int dx = -24; dx <= 24; dx += 4) {
            for (int dy = -32; dy <= 0; dy += 4) {
                for (int dz = -24; dz <= 24; dz += 4) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);
                    if (state.isAir()) { if (countAirInArea(world, pos) >= 10) caves++; }
                    else if (isOverworldOreBlock(state)) ores++;
                    else if (state.getBlock() instanceof net.minecraft.block.SpawnerBlock) spawners++;
                }
            }
        }
        return "underground:caves=" + caves + ":ores=" + ores + ":spawners=" + spawners;
    }

    private static int countAirInArea(ServerWorld world, BlockPos pos) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -2; dy <= 2; dy++)
                for (int dz = -2; dz <= 2; dz++)
                    if (world.getBlockState(pos.add(dx, dy, dz)).isAir()) count++;
        return count;
    }

    private static boolean isOverworldOreBlock(BlockState state) {
        return state.isOf(Blocks.IRON_ORE) || state.isOf(Blocks.DEEPSLATE_IRON_ORE)
            || state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE)
            || state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)
            || state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE)
            || state.isOf(Blocks.COPPER_ORE) || state.isOf(Blocks.DEEPSLATE_COPPER_ORE)
            || state.isOf(Blocks.LAPIS_ORE) || state.isOf(Blocks.DEEPSLATE_LAPIS_ORE)
            || state.isOf(Blocks.REDSTONE_ORE) || state.isOf(Blocks.DEEPSLATE_REDSTONE_ORE)
            || state.isOf(Blocks.EMERALD_ORE) || state.isOf(Blocks.DEEPSLATE_EMERALD_ORE);
    }

    /** Count animals by type in a radius. (from SurfaceResourceMapper) */
    public static Map<String, Integer> countAnimalsByTypeInArea(ServerWorld world, BlockPos center, int scanRadius) {
        if (world == null || center == null) return Map.of();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (AnimalEntity animal : world.getEntitiesByClass(AnimalEntity.class, new Box(center).expand(scanRadius), e -> e != null && e.isAlive())) {
            counts.merge(Registries.ENTITY_TYPE.getId(animal.getType()).getPath(), 1, Integer::sum);
        }
        return Map.copyOf(counts);
    }

    /** Conduct animal census with adult/baby breakdown. (from AnimalCensus) */
    public static Map<String, Integer> conductAnimalCensusInArea(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) return Map.of();
        Map<String, Integer> census = new LinkedHashMap<>();
        for (AnimalEntity animal : world.getEntitiesByClass(AnimalEntity.class, new Box(center).expand(Math.max(1, radius)), e -> e != null && e.isAlive())) {
            String key = Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
            census.merge(key, 1, Integer::sum);
            census.merge(animal.isBaby() ? key + "_baby" : key + "_adult", 1, Integer::sum);
        }
        return Map.copyOf(census);
    }

    /** Check if a pen is detected. (from AnimalPenDetector) */
    public static boolean detectAnimalPen(boolean hasFencePerimeter, int enclosedArea, int animalCount) {
        return hasFencePerimeter && Math.max(0, enclosedArea) >= 9 && Math.max(0, animalCount) > 0;
    }

    /** Classify pen size. (from AnimalPenDetector) */
    public static String classifyPenSize(int width, int depth) {
        int area = Math.max(1, width) * Math.max(1, depth);
        if (area >= 64) return "large";
        if (area >= 25) return "medium";
        return "small";
    }

    /** Check pen overcrowding. (from AnimalPenDetector) */
    public static boolean isPenOvercrowded(int animalCount, int area) {
        return Math.max(0, animalCount) * 4 > Math.max(1, area);
    }

    /** Scan 3x3 chunks for ore. (from MiningChunkScanner) */
    public static int scanChunksForOreCount(ServerWorld world, BlockPos focus, String query) {
        if (world == null || focus == null) return 0;
        String normalized = query == null || query.isBlank() ? "" : query.toLowerCase(Locale.ROOT);
        int baseChunkX = focus.getX() >> 4;
        int baseChunkZ = focus.getZ() >> 4;
        int matches = 0;
        for (int chunkX = baseChunkX - 1; chunkX <= baseChunkX + 1; chunkX++) {
            for (int chunkZ = baseChunkZ - 1; chunkZ <= baseChunkZ + 1; chunkZ++) {
                int minX = chunkX << 4;
                int minZ = chunkZ << 4;
                int yMin = Math.max(world.getBottomY(), focus.getY() - 8);
                int yMax = Math.min(world.getHeight() + world.getBottomY() - 1, focus.getY() + 8);
                for (int x = minX; x < minX + 16; x++) {
                    for (int y = yMin; y <= yMax; y++) {
                        for (int z = minZ; z < minZ + 16; z++) {
                            BlockState state = world.getBlockState(new BlockPos(x, y, z));
                            if (state != null && !state.isAir()) {
                                String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
                                if (normalized.isEmpty()) {
                                    if (blockId.contains("ore") || blockId.contains("debris")) matches++;
                                } else if (blockId.contains(normalized) || ("netherite".equals(normalized) && blockId.contains("ancient_debris"))) {
                                    matches++;
                                }
                            }
                        }
                    }
                }
            }
        }
        return matches;
    }
}
