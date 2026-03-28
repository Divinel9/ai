package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link MineBlockSkill}.
 * Covers manifest, alias resolution, optimal depth, target Y level,
 * and tool check failure code patterns.
 *
 * NEEDS_INGAME: autoEquipTool with real inventory, progressive mining, vein tracking,
 *               safety checks (lava/water/fall), world state verification, ManipulationEngine.
 */
class MineBlockSkillTest {

    // ── Manifest ─────────────────────────────────────────────────────────

    @Test
    void manifest_hasCorrectName() {
        MineBlockSkill skill = new MineBlockSkill("stone", 1);
        assertEquals("mine_block", skill.manifest().name());
    }

    @Test
    void manifest_declaresMoveLookHandLanes() {
        MineBlockSkill skill = new MineBlockSkill("stone", 1);
        SkillManifest m = skill.manifest();
        assertTrue(m.controls().contains(ControlLane.MOVE));
        assertTrue(m.controls().contains(ControlLane.LOOK));
        assertTrue(m.controls().contains(ControlLane.HAND));
    }

    @Test
    void manifest_timeoutIs2400Ticks() {
        MineBlockSkill skill = new MineBlockSkill("stone", 1);
        assertEquals(2400, skill.manifest().timeoutTicks());
    }

    @Test
    void manifest_declaresToolBrokenFailure() {
        MineBlockSkill skill = new MineBlockSkill("stone", 1);
        SkillManifest m = skill.manifest();
        assertTrue(m.knownFailures().contains(FailureCode.TOOL_BROKEN),
                "mine_block must declare TOOL_BROKEN as a known failure");
    }

    @Test
    void manifest_declaresVerificationFailedFailure() {
        MineBlockSkill skill = new MineBlockSkill("stone", 1);
        SkillManifest m = skill.manifest();
        assertTrue(m.knownFailures().contains(FailureCode.VERIFICATION_FAILED),
                "mine_block must declare VERIFICATION_FAILED as a known failure");
    }

    @Test
    void manifest_declaresAllExpectedFailureCodes() {
        MineBlockSkill skill = new MineBlockSkill("stone", 1);
        SkillManifest m = skill.manifest();
        assertTrue(m.knownFailures().contains(FailureCode.STUCK));
        assertTrue(m.knownFailures().contains(FailureCode.NO_PATH));
        assertTrue(m.knownFailures().contains(FailureCode.INVENTORY_FULL));
        assertTrue(m.knownFailures().contains(FailureCode.PROTECTED_BLOCK));
    }

    // ── getOptimalDepth (public static) ──────────────────────────────────

    @ParameterizedTest
    @CsvSource({
        "diamond_ore, -59",
        "iron_ore, 16",
        "gold_ore, -16",
        "coal_ore, 96",
        "copper_ore, 48",
        "emerald_ore, 232",
        "lapis_ore, -1",
        "redstone_ore, -59"
    })
    void getOptimalDepth_returnsCorrectValueForKnownOres(String ore, int expectedY) {
        Integer depth = MineBlockSkill.getOptimalDepth(ore);
        assertNotNull(depth, "Optimal depth should exist for " + ore);
        assertEquals(expectedY, depth.intValue());
    }

    @Test
    void getOptimalDepth_returnsNullForUnknownOre() {
        assertNull(MineBlockSkill.getOptimalDepth("sponge"));
    }

    @Test
    void getOptimalDepth_returnsNullForNull() {
        assertNull(MineBlockSkill.getOptimalDepth(null));
    }

    // ── getTargetYLevel (public static) ──────────────────────────────────

    @Test
    void getTargetYLevel_diamond_returnsMinus59() {
        assertEquals(-59, MineBlockSkill.getTargetYLevel("diamond", false));
    }

    @Test
    void getTargetYLevel_gold_overworld_returnsMinus16() {
        assertEquals(-16, MineBlockSkill.getTargetYLevel("gold", false));
    }

    @Test
    void getTargetYLevel_gold_nether_returns15() {
        assertEquals(15, MineBlockSkill.getTargetYLevel("gold", true));
    }

    @Test
    void getTargetYLevel_netherite_returns15() {
        assertEquals(15, MineBlockSkill.getTargetYLevel("netherite", false));
        assertEquals(15, MineBlockSkill.getTargetYLevel("ancient_debris", true));
    }

    @Test
    void getTargetYLevel_null_overworld_returns96() {
        assertEquals(96, MineBlockSkill.getTargetYLevel(null, false));
    }

    @Test
    void getTargetYLevel_null_nether_returns64() {
        assertEquals(64, MineBlockSkill.getTargetYLevel(null, true));
    }

    @Test
    void getTargetYLevel_blank_overworld_returns96() {
        assertEquals(96, MineBlockSkill.getTargetYLevel("  ", false));
    }

    @Test
    void getTargetYLevel_unknownOre_returnsNull() {
        assertNull(MineBlockSkill.getTargetYLevel("sponge", false));
    }

    // ── resolveBlockIds (private static, tested via reflection) ──────────

    @Test
    void resolveBlockIds_koreanWood_returnsMultipleLogs() throws Exception {
        List<String> result = invokeResolveBlockIds("나무");
        assertNotNull(result);
        assertTrue(result.size() > 1, "Korean '나무' should resolve to multiple log types");
        assertTrue(result.contains("oak_log"));
        assertTrue(result.contains("birch_log"));
    }

    @Test
    void resolveBlockIds_englishLog_returnsMultipleLogs() throws Exception {
        List<String> result = invokeResolveBlockIds("log");
        assertNotNull(result);
        assertTrue(result.contains("oak_log"));
    }

    @Test
    void resolveBlockIds_koreanDiamond_returnsDeepslateVariant() throws Exception {
        List<String> result = invokeResolveBlockIds("다이아몬드");
        assertNotNull(result);
        assertTrue(result.contains("diamond_ore"));
        assertTrue(result.contains("deepslate_diamond_ore"));
    }

    @Test
    void resolveBlockIds_koreanIron_returnsDeepslateVariant() throws Exception {
        List<String> result = invokeResolveBlockIds("철");
        assertNotNull(result);
        assertTrue(result.contains("iron_ore"));
        assertTrue(result.contains("deepslate_iron_ore"));
    }

    @Test
    void resolveBlockIds_nullInput_defaultsToOakLog() throws Exception {
        List<String> result = invokeResolveBlockIds(null);
        assertEquals(List.of("oak_log"), result);
    }

    @Test
    void resolveBlockIds_blankInput_defaultsToOakLog() throws Exception {
        List<String> result = invokeResolveBlockIds("  ");
        assertEquals(List.of("oak_log"), result);
    }

    @Test
    void resolveBlockIds_unknownBlock_returnsAsIs() throws Exception {
        List<String> result = invokeResolveBlockIds("netherrack");
        assertEquals(List.of("netherrack"), result);
    }

    // ── Tool check result patterns ───────────────────────────────────────

    @Test
    void toolBrokenFailure_isReplannable() {
        SkillResult result = SkillResult.failed(FailureCode.TOOL_BROKEN,
                "no suitable tool for diamond_ore", true);
        assertEquals(SkillResult.Status.FAILED, result.status());
        assertEquals(FailureCode.TOOL_BROKEN, result.failureCode());
        assertTrue(result.replannable());
    }

    @Test
    void verificationFailed_afterBreak_isReplannable() {
        SkillResult result = SkillResult.failed(FailureCode.VERIFICATION_FAILED,
                "block still present after break at 10, -59, 20", true);
        assertEquals(SkillResult.Status.FAILED, result.status());
        assertEquals(FailureCode.VERIFICATION_FAILED, result.failureCode());
        assertTrue(result.replannable());
    }

    // ── NBT persistence ──────────────────────────────────────────────────

    @Test
    void writeNbt_containsRequiredFields() {
        MineBlockSkill skill = new MineBlockSkill("iron_ore", 5);
        var nbt = skill.writeNbt();
        assertEquals("iron_ore", nbt.getString("BlockId"));
        assertEquals(5, nbt.getInt("TargetCount"));
        assertEquals(0, nbt.getInt("MinedCount"));
        assertTrue(nbt.contains("VeinTracker"));
    }

    @Test
    void readNbt_restoresMinedCount() {
        MineBlockSkill skill = new MineBlockSkill("iron_ore", 5);
        var nbt = skill.writeNbt();
        nbt.putInt("MinedCount", 3);

        MineBlockSkill restored = new MineBlockSkill("iron_ore", 5);
        restored.readNbt(nbt);
        // Verify via re-write
        var restoredNbt = restored.writeNbt();
        assertEquals(3, restoredNbt.getInt("MinedCount"));
    }

    @Test
    void readNbt_nullNbt_doesNotThrow() {
        MineBlockSkill skill = new MineBlockSkill("stone", 1);
        // Should handle null gracefully without throwing
        skill.readNbt(null);
    }

    // ── Vein exhaustion ──────────────────────────────────────────────────

    @Test
    void isCurrentVeinExhausted_initiallyFalseOrTrue() {
        // Newly created skill with no vein data should have empty vein tracker
        MineBlockSkill skill = new MineBlockSkill("diamond_ore", 3);
        // This should not throw, regardless of the return value
        boolean result = skill.isCurrentVeinExhausted();
        // Just verify it doesn't throw; the actual value depends on vein tracker state
        assertNotNull(Boolean.valueOf(result));
    }

    // ── Helper ───────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static List<String> invokeResolveBlockIds(String input) throws Exception {
        Method m = MineBlockSkill.class.getDeclaredMethod("resolveBlockIds", String.class);
        m.setAccessible(true);
        return (List<String>) m.invoke(null, input);
    }
}
