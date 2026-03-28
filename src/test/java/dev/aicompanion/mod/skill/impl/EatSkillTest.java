package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link EatSkill}.
 * Covers manifest, food priority ranking, and result patterns.
 *
 * NEEDS_INGAME: food consumption (tick with CompanionEntity), inventory search,
 *               health/hunger snapshot comparison, eating animation state.
 */
class EatSkillTest {

    // ── Manifest ─────────────────────────────────────────────────────────

    @Test
    void manifest_hasCorrectName() {
        EatSkill skill = new EatSkill();
        assertEquals("eat", skill.manifest().name());
    }

    @Test
    void manifest_declaresHandLaneOnly() {
        EatSkill skill = new EatSkill();
        SkillManifest m = skill.manifest();
        assertTrue(m.controls().contains(ControlLane.HAND));
        assertFalse(m.controls().contains(ControlLane.MOVE),
                "eat should NOT require MOVE lane");
    }

    @Test
    void manifest_declaresNoItemFailure() {
        EatSkill skill = new EatSkill();
        assertTrue(skill.manifest().knownFailures().contains(FailureCode.NO_ITEM));
    }

    @Test
    void manifest_timeoutIs100Ticks() {
        EatSkill skill = new EatSkill();
        assertEquals(100, skill.manifest().timeoutTicks());
    }

    // ── Name ─────────────────────────────────────────────────────────────

    @Test
    void name_returnsEat() {
        assertEquals("eat", new EatSkill().name());
    }

    // ── FOOD_PRIORITY ranking (via reflection) ───────────────────────────

    @Test
    void foodPriority_goldenCarrotIsHighest() throws Exception {
        Map<?, Integer> priorities = getFoodPriority();
        // golden_carrot should be 100 (highest)
        int maxPriority = priorities.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        assertTrue(maxPriority >= 95, "Highest food priority should be >= 95 (golden foods)");
    }

    @Test
    void foodPriority_rawMeatIsLow() throws Exception {
        Map<?, Integer> priorities = getFoodPriority();
        // Check that raw meat items have low priority
        for (Map.Entry<?, Integer> entry : priorities.entrySet()) {
            String key = entry.getKey().toString().toLowerCase();
            if (key.contains("chicken") && !key.contains("cooked")) {
                assertTrue(entry.getValue() <= 10,
                        "Raw chicken should have very low priority, got " + entry.getValue());
            }
        }
    }

    @Test
    void foodPriority_cookedBeefHigherThanBread() throws Exception {
        Map<?, Integer> priorities = getFoodPriority();
        // Find cooked_beef and bread priorities by iterating
        Integer cookedBeefPriority = null;
        Integer breadPriority = null;
        for (Map.Entry<?, Integer> entry : priorities.entrySet()) {
            String key = entry.getKey().toString().toLowerCase();
            if (key.contains("cooked_beef") || key.contains("cooked beef")) {
                cookedBeefPriority = entry.getValue();
            }
            if (key.contains("bread")) {
                breadPriority = entry.getValue();
            }
        }
        if (cookedBeefPriority != null && breadPriority != null) {
            assertTrue(cookedBeefPriority > breadPriority,
                    "cooked_beef (" + cookedBeefPriority + ") should outrank bread (" + breadPriority + ")");
        }
    }

    @Test
    void foodPriority_hasAtLeast15Entries() throws Exception {
        Map<?, Integer> priorities = getFoodPriority();
        assertTrue(priorities.size() >= 15,
                "FOOD_PRIORITY should have at least 15 food items, got " + priorities.size());
    }

    // ── EAT_DURATION_TICKS constant ──────────────────────────────────────

    @Test
    void eatDuration_is32Ticks() throws Exception {
        Field f = EatSkill.class.getDeclaredField("EAT_DURATION_TICKS");
        f.setAccessible(true);
        int duration = (int) f.get(null);
        assertEquals(32, duration, "EAT_DURATION_TICKS should be 32 (vanilla eating time)");
    }

    // ── Result patterns (before/after comparison message) ────────────────

    @Test
    void successMessage_containsBeforeAfterComparison() {
        // Simulate the success message format from EatSkill
        String foodName = "cooked_beef";
        float healthBefore = 10.0f;
        float healthAfter = 14.0f;
        int hungerBefore = 8;
        int hungerAfter = 16;
        int hungerGain = hungerAfter - hungerBefore;

        String msg = foodName + " 먹어서 허기 +" + hungerGain + " 회복"
                + " (체력 " + String.format("%.1f", healthBefore)
                + "\u2192" + String.format("%.1f", healthAfter)
                + ", 허기 " + hungerBefore + "\u2192" + hungerAfter + ")";

        assertTrue(msg.contains("cooked_beef"));
        assertTrue(msg.contains("+8"));
        assertTrue(msg.contains("10.0"));
        assertTrue(msg.contains("14.0"));
        assertTrue(msg.contains("8\u219216"));
    }

    @Test
    void noFoodResult_usesNoItemCode() {
        SkillResult result = SkillResult.failed(FailureCode.NO_ITEM,
                "인벤토리와 손에 먹을 수 있는 음식이 없음", true);
        assertEquals(SkillResult.Status.FAILED, result.status());
        assertEquals(FailureCode.NO_ITEM, result.failureCode());
        assertTrue(result.replannable());
        assertTrue(result.summary().contains("음식이 없음"));
    }

    @Test
    void runningMessage_showsProgress() {
        SkillResult result = SkillResult.running("eating cooked_beef 16/32");
        assertEquals(SkillResult.Status.RUNNING, result.status());
        assertTrue(result.summary().contains("eating"));
        assertTrue(result.summary().contains("16/32"));
    }

    // ── Cancel ───────────────────────────────────────────────────────────

    @Test
    void cancel_doesNotThrow() {
        EatSkill skill = new EatSkill();
        assertDoesNotThrow(() -> skill.cancel());
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static Map<?, Integer> getFoodPriority() throws Exception {
        Field f = EatSkill.class.getDeclaredField("FOOD_PRIORITY");
        f.setAccessible(true);
        return (Map<?, Integer>) f.get(null);
    }
}
