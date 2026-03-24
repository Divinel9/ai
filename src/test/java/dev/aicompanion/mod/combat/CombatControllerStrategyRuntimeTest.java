package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class CombatControllerStrategyRuntimeTest {
    @Test
    void surfacesEnvironmentStatusesForApproachPlanning() {
        assertEquals("combat:environment:cliff", CombatController.combatEnvironmentStatusForTest(70));
        assertEquals("combat:environment:water", CombatController.combatEnvironmentStatusForTest(60));
        assertEquals("combat:environment:cover", CombatController.combatEnvironmentStatusForTest(64));
    }

    @Test
    void surfacesDefenseStatusesForRetreatAndShieldPlay() {
        assertEquals("combat:defense:retreat", CombatController.combatDefenseStatusForTest(0.2F, 1));
        assertEquals("combat:defense:shield_up", CombatController.combatDefenseStatusForTest(0.8F, 5));
        assertEquals("combat:defense:hold_line", CombatController.combatDefenseStatusForTest(0.8F, 2));
    }

    @Test
    void surfacesLureStatusWithNormalizedTargetTypeAndSafeDistance() {
        assertEquals(
            "combat:lure:creeper:safe=20",
            CombatController.combatLureStatusForTest("minecraft:creeper", new BlockPos(5, 64, 5))
        );
    }

    @Test
    void recommendsCombatItemsOnlyForLowHealthThresholds() {
        assertTrue(CombatController.shouldUseCombatItemForTest("potion", 0.35F));
        assertTrue(CombatController.shouldUseCombatItemForTest("bread", 0.55F));
        assertFalse(CombatController.shouldUseCombatItemForTest("bread", 0.75F));
        assertFalse(CombatController.shouldUseCombatItemForTest("stick", 0.20F));
    }

    @Test
    void surfacesWeaponAndStatsStatuses() {
        assertEquals("combat:weapon:bow", CombatController.combatWeaponStatusForTest("bow"));
        assertEquals("combat:stats:mob=creeper", CombatController.combatStatsStatusForTest("minecraft:creeper"));
        assertEquals("combat:style:creeper=aggressive", CombatController.combatStyleStatusForTest("minecraft:creeper", 0.8F));
        assertEquals("combat:inventory:top=diamond", CombatController.combatInventoryStatusForTest("minecraft:diamond"));
        assertEquals("combat:experience:mob=creeper:count=3", CombatController.combatExperienceStatusForTest("minecraft:creeper", 3));
    }

    @Test
    void surfacesPostCombatStatusesForRecoveryAndLoot() {
        assertEquals("combat:post_recover:wait=200", CombatController.postCombatStatusForTest(0.4F, new BlockPos(0, 64, 0)));
        assertEquals("combat:post_loot:radius=8:delay=40", CombatController.postCombatStatusForTest(0.8F, new BlockPos(0, 64, 0)));
    }

    @Test
    void surfacesMobSpecificStatuses() {
        assertEquals("combat:mob_specific:creeper:weapon=bow", CombatController.mobSpecificStatusForTest("creeper"));
        assertEquals("combat:mob_specific:enderman:look_pitch=45", CombatController.mobSpecificStatusForTest("enderman"));
        assertEquals("combat:mob_specific:wither_skeleton:shield=true", CombatController.mobSpecificStatusForTest("wither_skeleton"));
    }

    @Test
    void choosesEvasionAndHighGroundForRangedThreats() {
        assertTrue(CombatController.shouldUseZigzagEvasionForTest("skeleton", 7.0D));
        assertFalse(CombatController.shouldUseZigzagEvasionForTest("zombie", 7.0D));
        assertTrue(CombatController.shouldUseHighGroundForTest("witch", 7.0D, "cover"));
        assertFalse(CombatController.shouldUseHighGroundForTest("zombie", 3.0D, "water"));
    }
}
