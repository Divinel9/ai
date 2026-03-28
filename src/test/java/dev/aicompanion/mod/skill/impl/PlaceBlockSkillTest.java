package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PlaceBlockSkill}.
 * Tests manifest declaration, constructor logic, and result patterns.
 * NEEDS_INGAME: actual placement verification (world state check), VERIFICATION_FAILED path,
 *               findAdjacentStandPos with real world, ManipulationEngine integration.
 */
class PlaceBlockSkillTest {

    // ── Manifest ─────────────────────────────────────────────────────────

    @Test
    void manifest_hasCorrectName() {
        PlaceBlockSkill skill = new PlaceBlockSkill("stone", 0, 64, 0);
        assertEquals("place_block", skill.manifest().name());
    }

    @Test
    void manifest_declaresMoveLookHandLanes() {
        PlaceBlockSkill skill = new PlaceBlockSkill("stone", 0, 64, 0);
        SkillManifest m = skill.manifest();
        assertTrue(m.controls().contains(ControlLane.MOVE));
        assertTrue(m.controls().contains(ControlLane.LOOK));
        assertTrue(m.controls().contains(ControlLane.HAND));
    }

    @Test
    void manifest_declaresNoItemAndProtectedBlockFailures() {
        PlaceBlockSkill skill = new PlaceBlockSkill("stone", 0, 64, 0);
        SkillManifest m = skill.manifest();
        assertTrue(m.knownFailures().contains(FailureCode.NO_ITEM));
        assertTrue(m.knownFailures().contains(FailureCode.PROTECTED_BLOCK));
    }

    @Test
    void manifest_timeoutIs200Ticks() {
        PlaceBlockSkill skill = new PlaceBlockSkill("stone", 0, 64, 0);
        assertEquals(200, skill.manifest().timeoutTicks());
    }

    // ── Name ─────────────────────────────────────────────────────────────

    @Test
    void name_returnsPlaceBlock() {
        PlaceBlockSkill skill = new PlaceBlockSkill("oak_planks", 10, 65, 20);
        assertEquals("place_block", skill.name());
    }

    // ── VERIFICATION_FAILED failure code exists ──────────────────────────

    @Test
    void verificationFailedCodeExists() {
        // Ensure VERIFICATION_FAILED is a valid FailureCode (used by PlaceBlockSkill for world state check)
        assertNotNull(FailureCode.VERIFICATION_FAILED);
    }

    // ── SkillResult patterns used by PlaceBlockSkill ─────────────────────

    @Test
    void resultPatterns_failedWithVerificationCode() {
        SkillResult result = SkillResult.failed(FailureCode.VERIFICATION_FAILED,
                "placed but verification failed: block is still air at 0, 64, 0", true);
        assertEquals(SkillResult.Status.FAILED, result.status());
        assertEquals(FailureCode.VERIFICATION_FAILED, result.failureCode());
        assertTrue(result.replannable(), "VERIFICATION_FAILED should be replannable");
        assertTrue(result.summary().contains("verification failed"));
    }

    @Test
    void resultPatterns_successContainsBlockAndPos() {
        SkillResult result = SkillResult.success("placed stone at 10, 64, 20");
        assertEquals(SkillResult.Status.SUCCESS, result.status());
        assertTrue(result.summary().contains("stone"));
        assertTrue(result.summary().contains("10, 64, 20"));
    }

    @Test
    void resultPatterns_runningForMovement() {
        SkillResult result = SkillResult.running("moving to placement pos");
        assertEquals(SkillResult.Status.RUNNING, result.status());
        assertTrue(result.summary().contains("moving"));
    }

    @Test
    void resultPatterns_failedPosOccupied() {
        SkillResult result = SkillResult.failed("pos_occupied");
        assertEquals(SkillResult.Status.FAILED, result.status());
        assertEquals("pos_occupied", result.summary());
    }
}
