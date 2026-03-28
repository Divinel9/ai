package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.util.SubsystemInvocationSupport;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

public final class CombatSubsystemIntegrator {
    private final CombatAggroManager combatAggroManager = new CombatAggroManager();
    private final CombatAoeDamagePredictor combatAoeDamagePredictor = new CombatAoeDamagePredictor();
    private final CombatBlockPlaceDefense combatBlockPlaceDefense = new CombatBlockPlaceDefense();
    private final CombatBossTimerDisplay combatBossTimerDisplay = new CombatBossTimerDisplay();
    private final CombatCaveSpecialist combatCaveSpecialist = new CombatCaveSpecialist();
    private final CombatCriticalHitDetector combatCriticalHitDetector = new CombatCriticalHitDetector();
    private final CombatDeathAnalysis combatDeathAnalysis = new CombatDeathAnalysis();
    private final CombatDodgeController combatDodgeController = new CombatDodgeController();
    private final CombatEnchantmentAnalyzer combatEnchantmentAnalyzer = new CombatEnchantmentAnalyzer();
    private final CombatEndSpecialist combatEndSpecialist = new CombatEndSpecialist();
    private final CombatEnviroDamageTracker combatEnviroDamageTracker = new CombatEnviroDamageTracker();
    private final CombatEscortController combatEscortController = new CombatEscortController();
    private final CombatFlankingDetector combatFlankingDetector = new CombatFlankingDetector();
    private final CombatFoodBuffManager combatFoodBuffManager = new CombatFoodBuffManager();
    private final CombatHealingController combatHealingController = new CombatHealingController();
    private final CombatKillStreakTracker combatKillStreakTracker = new CombatKillStreakTracker();
    private final CombatLootPriority combatLootPriority = new CombatLootPriority();
    private final CombatMeleePatternAnalyzer combatMeleePatternAnalyzer = new CombatMeleePatternAnalyzer();
    private final CombatMinibossHandler combatMinibossHandler = new CombatMinibossHandler();
    private final CombatMobWeaknessDatabase combatMobWeaknessDatabase = new CombatMobWeaknessDatabase();
    private final CombatMountedCombat combatMountedCombat = new CombatMountedCombat();
    private final CombatNetherSpecialist combatNetherSpecialist = new CombatNetherSpecialist();
    private final CombatOceanSpecialist combatOceanSpecialist = new CombatOceanSpecialist();
    private final CombatParryController combatParryController = new CombatParryController();
    private final CombatPhantomCounter combatPhantomCounter = new CombatPhantomCounter();
    private final CombatPostAnalyzer combatPostAnalyzer = new CombatPostAnalyzer();
    private final CombatPotionController combatPotionController = new CombatPotionController();
    private final CombatPotionEffectTracker combatPotionEffectTracker = new CombatPotionEffectTracker();
    private final CombatPvEScorecard combatPvEScorecard = new CombatPvEScorecard();
    private final CombatRaidDefender combatRaidDefender = new CombatRaidDefender();
    private final CombatRangedAimAssist combatRangedAimAssist = new CombatRangedAimAssist();
    private final CombatReviveAssist combatReviveAssist = new CombatReviveAssist();
    private final CombatSiegeController combatSiegeController = new CombatSiegeController();
    private final CombatSoundCueDetector combatSoundCueDetector = new CombatSoundCueDetector();
    private final CombatSpawnPrediction combatSpawnPrediction = new CombatSpawnPrediction();
    private final CombatTacticalRetreat combatTacticalRetreat = new CombatTacticalRetreat();
    private final CombatTerrainExploiter combatTerrainExploiter = new CombatTerrainExploiter();
    private final CombatUnderwaterCombat combatUnderwaterCombat = new CombatUnderwaterCombat();
    private final CombatWeaponSwapController combatWeaponSwapController = new CombatWeaponSwapController();
    private final List<Object> subsystems = List.of(
        this.combatAggroManager,
        this.combatAoeDamagePredictor,
        this.combatBlockPlaceDefense,
        this.combatBossTimerDisplay,
        this.combatCaveSpecialist,
        this.combatCriticalHitDetector,
        this.combatDeathAnalysis,
        this.combatDodgeController,
        this.combatEnchantmentAnalyzer,
        this.combatEndSpecialist,
        this.combatEnviroDamageTracker,
        this.combatEscortController,
        this.combatFlankingDetector,
        this.combatFoodBuffManager,
        this.combatHealingController,
        this.combatKillStreakTracker,
        this.combatLootPriority,
        this.combatMeleePatternAnalyzer,
        this.combatMinibossHandler,
        this.combatMobWeaknessDatabase,
        this.combatMountedCombat,
        this.combatNetherSpecialist,
        this.combatOceanSpecialist,
        this.combatParryController,
        this.combatPhantomCounter,
        this.combatPostAnalyzer,
        this.combatPotionController,
        this.combatPotionEffectTracker,
        this.combatPvEScorecard,
        this.combatRaidDefender,
        this.combatRangedAimAssist,
        this.combatReviveAssist,
        this.combatSiegeController,
        this.combatSoundCueDetector,
        this.combatSpawnPrediction,
        this.combatTacticalRetreat,
        this.combatTerrainExploiter,
        this.combatUnderwaterCombat,
        this.combatWeaponSwapController
    );

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long gameTick = companion.getWorld().getTime();
        int phase = (int) Math.floorMod(gameTick, 10L);
        for (int index = phase; index < this.subsystems.size(); index += 10) {
            try {
                SubsystemInvocationSupport.invokeTick(this.subsystems.get(index), companion, gameTick);
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[CombatSubsystemIntegrator] Swallowed exception", ignored);
            }
        }
    }
}
