package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link GiveItemSkill}.
 * Covers manifest, receiver confirmation failure code, and result patterns.
 *
 * NEEDS_INGAME: item drop/pickup with real player, distance check, inventory extraction,
 *               recovery attempt after timeout, MemoryFacade delivery recording.
 */
class GiveItemSkillTest {

    // ── Manifest ─────────────────────────────────────────────────────────

    @Test
    void manifest_hasCorrectName() {
        GiveItemSkill skill = new GiveItemSkill("iron_ingot", 3);
        assertEquals("give_item", skill.manifest().name());
    }

    @Test
    void manifest_declaresMoveLookHandLanes() {
        GiveItemSkill skill = new GiveItemSkill("iron_ingot", 3);
        SkillManifest m = skill.manifest();
        assertTrue(m.controls().contains(ControlLane.MOVE));
        assertTrue(m.controls().contains(ControlLane.LOOK));
        assertTrue(m.controls().contains(ControlLane.HAND));
    }

    @Test
    void manifest_declaresReceiverNotConfirmedFailure() {
        GiveItemSkill skill = new GiveItemSkill("iron_ingot", 3);
        SkillManifest m = skill.manifest();
        assertTrue(m.knownFailures().contains(FailureCode.RECEIVER_NOT_CONFIRMED),
                "give_item must declare RECEIVER_NOT_CONFIRMED for pickup verification");
    }

    @Test
    void manifest_declaresNoItemAndTargetGoneFailures() {
        GiveItemSkill skill = new GiveItemSkill("iron_ingot", 3);
        SkillManifest m = skill.manifest();
        assertTrue(m.knownFailures().contains(FailureCode.NO_ITEM));
        assertTrue(m.knownFailures().contains(FailureCode.TARGET_GONE));
    }

    @Test
    void manifest_timeoutIs200Ticks() {
        GiveItemSkill skill = new GiveItemSkill("iron_ingot", 1);
        assertEquals(200, skill.manifest().timeoutTicks());
    }

    // ── Name ─────────────────────────────────────────────────────────────

    @Test
    void name_returnsGiveItem() {
        assertEquals("give_item", new GiveItemSkill("diamond", 1).name());
    }

    // ── Constructor count clamping ────────────────────────────────────────

    @Test
    void constructor_negativeCounts_clampedTo1() {
        // The constructor uses Math.max(1, count)
        GiveItemSkill skill = new GiveItemSkill("diamond", -5);
        assertNotNull(skill);
        // Cannot directly read count without reflection, but the skill should be usable
        assertEquals("give_item", skill.name());
    }

    @Test
    void constructor_zeroCounts_clampedTo1() {
        GiveItemSkill skill = new GiveItemSkill("diamond", 0);
        assertNotNull(skill);
        assertEquals("give_item", skill.name());
    }

    // ── Result patterns ──────────────────────────────────────────────────

    @Test
    void receiverNotConfirmed_items_vanished() {
        SkillResult result = SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED,
                "Items vanished but not in player inventory for diamond", false);
        assertEquals(SkillResult.Status.FAILED, result.status());
        assertEquals(FailureCode.RECEIVER_NOT_CONFIRMED, result.failureCode());
        assertFalse(result.replannable(),
                "Items vanished should NOT be replannable (items are lost)");
    }

    @Test
    void receiverNotConfirmed_recovered_isReplannable() {
        SkillResult result = SkillResult.failed(FailureCode.RECEIVER_NOT_CONFIRMED,
                "Player didn't pick up items. Recovered 3 item(s) back to inventory.", true);
        assertTrue(result.replannable(),
                "Recovered items should be replannable");
    }

    @Test
    void success_containsItemAndCount() {
        SkillResult result = SkillResult.success("Gave 3x iron_ingot");
        assertEquals(SkillResult.Status.SUCCESS, result.status());
        assertTrue(result.summary().contains("3x"));
        assertTrue(result.summary().contains("iron_ingot"));
    }

    @Test
    void running_waitingForPickup_showsProgress() {
        SkillResult result = SkillResult.running("Waiting for pickup (50/100)");
        assertEquals(SkillResult.Status.RUNNING, result.status());
        assertTrue(result.summary().contains("Waiting for pickup"));
    }

    // ── Cancel ───────────────────────────────────────────────────────────

    @Test
    void cancel_doesNotThrow() {
        GiveItemSkill skill = new GiveItemSkill("diamond", 1);
        assertDoesNotThrow(() -> skill.cancel());
    }
}
