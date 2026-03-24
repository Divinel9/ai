package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalThreatSelector {
    private static final int PRIORITY_DEFAULT = 20;
    private static final int PRIORITY_SKELETON = 40;
    private static final int PRIORITY_PILLAGER = 55;
    private static final int PRIORITY_WITCH = 60;
    private static final int PRIORITY_BLAZE = 65;
    private static final int PRIORITY_PHANTOM = 70;
    private static final int PRIORITY_EVOKER = 90;
    private static final int PRIORITY_CREEPER = 100;
    private static final int PRIORITY_WARDEN = 120;
    private static final int GROUP_PRESSURE_TYPE_PAIR_BONUS = 12;
    private static final int GROUP_PRESSURE_TYPE_SWARM_BONUS = 22;
    private static final int GROUP_PRESSURE_FAMILY_PAIR_BONUS = 10;
    private static final int GROUP_PRESSURE_FAMILY_SWARM_BONUS = 18;
    private static final double CREEPER_CRITICAL_DISTANCE = 9.0D;
    private static final double WARDEN_CRITICAL_DISTANCE = 16.0D;
    private static final int CRITICAL_RANGE_PRIORITY_BONUS = 25;
    private static final UtilitySurvivalCreeperDistance CREEPER_DISTANCE = new UtilitySurvivalCreeperDistance();
    private static final UtilitySurvivalSkeletonDodge SKELETON_DODGE = new UtilitySurvivalSkeletonDodge();
    private static final UtilitySurvivalZombieSiege ZOMBIE_SIEGE = new UtilitySurvivalZombieSiege();
    private static final UtilitySurvivalSpiderAmbush SPIDER_AMBUSH = new UtilitySurvivalSpiderAmbush();
    private static final UtilitySurvivalEndermanPrevention ENDERMAN_PREVENTION = new UtilitySurvivalEndermanPrevention();
    private static final UtilitySurvivalBlazeDodge BLAZE_DODGE = new UtilitySurvivalBlazeDodge();
    private static final UtilitySurvivalGhastDeflect GHAST_DEFLECT = new UtilitySurvivalGhastDeflect();
    private static final UtilitySurvivalElderGuardianResponse ELDER_GUARDIAN_RESPONSE = new UtilitySurvivalElderGuardianResponse();
    private static final UtilitySurvivalGuardianDodge GUARDIAN_DODGE = new UtilitySurvivalGuardianDodge();
    private static final UtilitySurvivalShulkerDodge SHULKER_DODGE = new UtilitySurvivalShulkerDodge();
    private static final UtilitySurvivalEvokerResponse EVOKER_RESPONSE = new UtilitySurvivalEvokerResponse();
    private static final UtilitySurvivalVindicatorResponse VINDICATOR_RESPONSE = new UtilitySurvivalVindicatorResponse();
    private static final UtilitySurvivalPillagerResponse PILLAGER_RESPONSE = new UtilitySurvivalPillagerResponse();
    private static final UtilitySurvivalRavagerResponse RAVAGER_RESPONSE = new UtilitySurvivalRavagerResponse();
    private static final UtilitySurvivalPhantomResponse PHANTOM_RESPONSE = new UtilitySurvivalPhantomResponse();
    private static final UtilitySurvivalHoglinResponse HOGLIN_RESPONSE = new UtilitySurvivalHoglinResponse();
    private static final UtilitySurvivalMagmaCubeResponse MAGMA_CUBE_RESPONSE = new UtilitySurvivalMagmaCubeResponse();
    private static final UtilitySurvivalSlimeResponse SLIME_RESPONSE = new UtilitySurvivalSlimeResponse();
    private static final UtilitySurvivalSilverfishSwarm SILVERFISH_SWARM = new UtilitySurvivalSilverfishSwarm();
    private static final UtilitySurvivalWitchDodge WITCH_DODGE = new UtilitySurvivalWitchDodge();
    private static final UtilitySurvivalDrownedTrident DROWNED_TRIDENT = new UtilitySurvivalDrownedTrident();
    private static final UtilitySurvivalStraySlowness STRAY_SLOWNESS = new UtilitySurvivalStraySlowness();
    private static final UtilitySurvivalHuskHunger HUSK_HUNGER = new UtilitySurvivalHuskHunger();
    private static final UtilitySurvivalWardenStealth WARDEN_STEALTH = new UtilitySurvivalWardenStealth();

    private UtilitySurvivalThreatSelector() {
    }

    static String selectPrimaryThreatStatus(
        net.minecraft.entity.LivingEntity companion,
        List<HostileEntity> nearbyHostiles,
        long currentTick,
        InventoryController inventoryController
    ) {
        if (companion == null || nearbyHostiles == null || nearbyHostiles.isEmpty()) {
            return "";
        }
        List<ThreatHint> threatHints = nearbyHostiles.stream()
            .filter(HostileEntity::isAlive)
            .map(hostile -> new ThreatHint(typeId(hostile), hostile.getBlockPos()))
            .toList();
        ThreatContext primaryThreat = selectPrimaryThreatContext(threatHints, companion.getBlockPos());
        if (primaryThreat == null) {
            return "";
        }
        return survivalThreatStatusForContext(
            primaryThreat,
            companion.getBlockPos(),
            companion.getHealth(),
            currentTick,
            inventoryController
        );
    }

    static String selectPrimaryThreatTypeForTest(List<ThreatHint> nearbyHostiles, BlockPos companionPos) {
        ThreatContext primaryThreat = selectPrimaryThreatContext(nearbyHostiles, companionPos);
        return primaryThreat == null ? "" : primaryThreat.typeId();
    }

    static String selectPrimaryThreatStatusForTest(
        List<ThreatHint> nearbyHostiles,
        BlockPos companionPos,
        double health,
        long currentTick,
        InventoryController inventoryController
    ) {
        ThreatContext primaryThreat = selectPrimaryThreatContext(nearbyHostiles, companionPos);
        if (primaryThreat == null) {
            return "";
        }
        return survivalThreatStatusForContext(primaryThreat, companionPos, health, currentTick, inventoryController);
    }

    private static ThreatContext selectPrimaryThreatContext(List<ThreatHint> nearbyHostiles, BlockPos companionPos) {
        if (nearbyHostiles == null || nearbyHostiles.isEmpty()) {
            return null;
        }
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        List<ThreatHint> validHints = nearbyHostiles.stream()
            .filter(hint -> hint != null && hint.typeId() != null && !hint.typeId().isBlank())
            .toList();
        if (validHints.isEmpty()) {
            return null;
        }
        Map<String, Integer> typeCounts = countByType(validHints);
        Map<String, Integer> familyCounts = countByFamily(validHints);
        return validHints.stream()
            .max(Comparator
                .comparingInt((ThreatHint hint) -> threatPriorityScore(
                    hint.typeId(),
                    threatDistance(safeCompanionPos, hint.position()),
                    typeCounts.getOrDefault(normalizeThreatType(hint.typeId()), 0),
                    familyCounts.getOrDefault(threatFamily(hint.typeId()), 0)
                ))
                .thenComparingDouble(hint -> -threatDistance(safeCompanionPos, hint.position())))
            .map(hint -> new ThreatContext(
                hint.typeId(),
                hint.position(),
                typeCounts.getOrDefault(normalizeThreatType(hint.typeId()), 1),
                familyCounts.getOrDefault(threatFamily(hint.typeId()), 1)
            ))
            .orElse(null);
    }

    private static String survivalThreatStatusForContext(
        ThreatContext threatContext,
        BlockPos companionPos,
        double health,
        long currentTick,
        InventoryController inventoryController
    ) {
        if (threatContext == null) {
            return "";
        }
        return survivalThreatStatusForType(
            threatContext.typeId(),
            threatContext.position(),
            companionPos,
            health,
            currentTick,
            inventoryController,
            threatContext.sameTypeCount(),
            threatContext.sameFamilyCount()
        );
    }

    static String survivalThreatStatusForType(
        String mobType,
        BlockPos hostilePos,
        BlockPos companionPos,
        double health,
        long currentTick,
        InventoryController inventoryController
    ) {
        return survivalThreatStatusForType(mobType, hostilePos, companionPos, health, currentTick, inventoryController, 1);
    }

    static String survivalThreatStatusForType(
        String mobType,
        BlockPos hostilePos,
        BlockPos companionPos,
        double health,
        long currentTick,
        InventoryController inventoryController,
        int sameTypeCount
    ) {
        return survivalThreatStatusForType(mobType, hostilePos, companionPos, health, currentTick, inventoryController, sameTypeCount, sameTypeCount);
    }

    static String survivalThreatStatusForType(
        String mobType,
        BlockPos hostilePos,
        BlockPos companionPos,
        double health,
        long currentTick,
        InventoryController inventoryController,
        int sameTypeCount,
        int sameFamilyCount
    ) {
        String safeMobType = mobType == null ? "" : mobType;
        int safeTypeCount = Math.max(1, sameTypeCount);
        int safeFamilyCount = Math.max(safeTypeCount, sameFamilyCount);
        int shieldCount = inventoryController == null ? 0 : inventoryController.countMatchingTarget("shield");
        int pumpkinCount = inventoryController == null ? 0 : inventoryController.countMatchingTarget(UtilitySurvivalEndermanPrevention.PUMPKIN_HEAD);
        int fireResistCount = inventoryController == null ? 0 : inventoryController.countMatchingTarget("fire_resistance_potion");
        int milkCount = inventoryController == null ? 0 : inventoryController.countMatchingTarget("milk_bucket");
        int totemCount = inventoryController == null ? 0 : inventoryController.countMatchingTarget("totem_of_undying");
        int warpedFungusCount = inventoryController == null ? 0 : inventoryController.countMatchingTarget(UtilitySurvivalHoglinResponse.WARPED_FUNGUS);
        return switch (safeMobType) {
            case "creeper" -> CREEPER_DISTANCE.maintainDistance(hostilePos, companionPos);
            case "skeleton", "bogged" -> SKELETON_DODGE.planDodge(hostilePos, companionPos, shieldCount > 0);
            case "zombie" -> ZOMBIE_SIEGE.handleZombieSiege(safeTypeCount, hostilePos, UtilityTaskController.canSleepAtTime(currentTick));
            case "spider", "cave_spider" -> SPIDER_AMBUSH.detectSpiderAmbush(companionPos, null);
            case "enderman" -> ENDERMAN_PREVENTION.preventEndermanAggro(true, pumpkinCount > 0);
            case "blaze" -> BLAZE_DODGE.planBlazeDodge(hostilePos, companionPos, fireResistCount > 0);
            case "ghast" -> GHAST_DEFLECT.planGhastDeflect(hostilePos, hostilePos, companionPos);
            case "elder_guardian" -> ELDER_GUARDIAN_RESPONSE.respondToElderGuardian(true, java.util.Map.of("milk_bucket", milkCount));
            case "guardian" -> GUARDIAN_DODGE.planGuardianDodge(hostilePos, companionPos, true);
            case "shulker" -> SHULKER_DODGE.planShulkerDodge(hostilePos, companionPos);
            case "evoker" -> EVOKER_RESPONSE.respondToEvoker(hostilePos, companionPos, totemCount > 0);
            case "vindicator" -> VINDICATOR_RESPONSE.respondToVindicator(hostilePos, health, shieldCount > 0);
            case "pillager" -> PILLAGER_RESPONSE.respondToPillagerGroup(hostilePos, companionPos, safeTypeCount, safeFamilyCount, shieldCount > 0);
            case "ravager" -> RAVAGER_RESPONSE.respondToRavager(hostilePos, health);
            case "phantom" -> PHANTOM_RESPONSE.respondToPhantom(safeTypeCount, 0L, Math.max(currentTick, UtilitySurvivalPhantomResponse.PHANTOM_SPAWN_THRESHOLD_TICKS));
            case "hoglin" -> HOGLIN_RESPONSE.respondToHoglin(hostilePos, warpedFungusCount > 0);
            case "magma_cube" -> MAGMA_CUBE_RESPONSE.respondToMagmaCube(UtilitySurvivalMagmaCubeResponse.MAGMA_CUBE_LARGE_SIZE, hostilePos);
            case "slime" -> SLIME_RESPONSE.respondToSlime(UtilitySurvivalSlimeResponse.SLIME_LARGE_SIZE, hostilePos);
            case "silverfish" -> SILVERFISH_SWARM.respondToSilverfishSwarm(UtilitySurvivalSilverfishSwarm.SILVERFISH_SWARM_THRESHOLD, hostilePos);
            case "witch" -> WITCH_DODGE.planWitchDodgeGroup(hostilePos, companionPos, safeTypeCount, safeFamilyCount);
            case "drowned" -> DROWNED_TRIDENT.respondToDrownedTrident(hostilePos, true);
            case "stray" -> STRAY_SLOWNESS.respondToStraySlowness(true, health);
            case "husk" -> HUSK_HUNGER.respondToHuskHunger(true, 6);
            case "warden" -> WARDEN_STEALTH.activateStealthMode(hostilePos, companionPos);
            default -> "";
        };
    }

    private static int threatPriorityScore(String mobType, double distance, int sameTypeCount, int sameFamilyCount) {
        String safeMobType = normalizeThreatType(mobType);
        int basePriority = switch (safeMobType) {
            case "warden" -> PRIORITY_WARDEN;
            case "creeper" -> PRIORITY_CREEPER;
            case "evoker" -> PRIORITY_EVOKER;
            case "phantom" -> PRIORITY_PHANTOM;
            case "blaze" -> PRIORITY_BLAZE;
            case "witch" -> PRIORITY_WITCH;
            case "pillager", "vindicator", "ravager" -> PRIORITY_PILLAGER;
            case "skeleton", "bogged", "stray" -> PRIORITY_SKELETON;
            default -> PRIORITY_DEFAULT;
        };
        int pressureBonus = groupPressureBonus(sameTypeCount, sameFamilyCount);
        if ("creeper".equals(safeMobType) && distance <= CREEPER_CRITICAL_DISTANCE) {
            return basePriority + CRITICAL_RANGE_PRIORITY_BONUS + pressureBonus;
        }
        if ("warden".equals(safeMobType) && distance <= WARDEN_CRITICAL_DISTANCE) {
            return basePriority + CRITICAL_RANGE_PRIORITY_BONUS + pressureBonus;
        }
        return basePriority + pressureBonus;
    }

    private static String typeId(HostileEntity hostile) {
        return Registries.ENTITY_TYPE.getId(hostile.getType()).getPath();
    }

    private static double threatDistance(BlockPos companionPos, BlockPos hostilePos) {
        BlockPos safeCompanionPos = companionPos == null ? BlockPos.ORIGIN : companionPos;
        BlockPos safeHostilePos = hostilePos == null ? BlockPos.ORIGIN : hostilePos;
        return Math.sqrt(safeCompanionPos.getSquaredDistance(safeHostilePos));
    }

    private static Map<String, Integer> countByType(List<ThreatHint> nearbyHostiles) {
        Map<String, Integer> counts = new HashMap<>();
        for (ThreatHint hint : nearbyHostiles) {
            counts.merge(normalizeThreatType(hint.typeId()), 1, Integer::sum);
        }
        return counts;
    }

    private static Map<String, Integer> countByFamily(List<ThreatHint> nearbyHostiles) {
        Map<String, Integer> counts = new HashMap<>();
        for (ThreatHint hint : nearbyHostiles) {
            counts.merge(threatFamily(hint.typeId()), 1, Integer::sum);
        }
        return counts;
    }

    private static int groupPressureBonus(int sameTypeCount, int sameFamilyCount) {
        int normalizedTypeCount = Math.max(0, sameTypeCount);
        int normalizedFamilyCount = Math.max(0, sameFamilyCount);
        int typeBonus = normalizedTypeCount >= 3 ? GROUP_PRESSURE_TYPE_SWARM_BONUS : normalizedTypeCount >= 2 ? GROUP_PRESSURE_TYPE_PAIR_BONUS : 0;
        int familyBonus = normalizedFamilyCount >= 3 ? GROUP_PRESSURE_FAMILY_SWARM_BONUS : normalizedFamilyCount >= 2 ? GROUP_PRESSURE_FAMILY_PAIR_BONUS : 0;
        return typeBonus + familyBonus;
    }

    private static String normalizeThreatType(String mobType) {
        return mobType == null ? "" : mobType.toLowerCase(java.util.Locale.ROOT);
    }

    private static String threatFamily(String mobType) {
        return switch (normalizeThreatType(mobType)) {
            case "skeleton", "bogged", "stray", "pillager" -> "ranged";
            case "evoker", "witch" -> "caster";
            case "phantom", "ghast", "blaze" -> "aerial";
            case "vindicator", "ravager", "hoglin" -> "brute";
            case "creeper" -> "explosive";
            case "warden" -> "apex";
            default -> "default";
        };
    }

    record ThreatHint(String typeId, BlockPos position) {
    }

    private record ThreatContext(String typeId, BlockPos position, int sameTypeCount, int sameFamilyCount) {
    }
}
