package dev.aicompanion.mod.memory.runtime;

import static org.junit.jupiter.api.Assertions.*;

import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.AutonomyMemory;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.DialogueMemory;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.FailureEntry;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.HotPathMemory;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.PromiseEntry;
import dev.aicompanion.mod.memory.runtime.MemoryFacade.SkillStatsEntry;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for MemoryFacade retrieval layer additions and autonomy integration methods.
 */
final class MemoryFacadeRetrievalTest {

    private MemoryFacade facade;

    @BeforeEach
    void setUp() {
        facade = new MemoryFacade(new MemorySystem());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // getForHotPath
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void getForHotPath_returnsActivePromises() {
        facade.recordPromise("gather wood", 100L);
        facade.recordPromise("build house", 200L);
        facade.fulfillPromise("gather wood", 300L);

        HotPathMemory hot = facade.getForHotPath();

        assertEquals(1, hot.activePromises().size());
        assertTrue(hot.activePromises().contains("build house"));
        assertFalse(hot.activePromises().contains("gather wood"));
    }

    @Test
    void getForHotPath_returnsEmptyWhenNoPromises() {
        HotPathMemory hot = facade.getForHotPath();

        assertTrue(hot.activePromises().isEmpty());
        assertEquals(0, hot.failureCount());
        assertEquals("normal", hot.reportStyle());
        assertNull(hot.pendingItemReturn());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // getForAutonomy
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void getForAutonomy_returnsUnfulfilledPromises() {
        facade.recordPromise("mine diamonds", 100L);
        facade.recordPromise("deliver iron", 200L);
        facade.fulfillPromise("mine diamonds", 300L);

        AutonomyMemory auto = facade.getForAutonomy();

        assertEquals(1, auto.unfulfilledPromises().size());
        assertEquals("deliver iron", auto.unfulfilledPromises().get(0).text());
        assertFalse(auto.unfulfilledPromises().get(0).fulfilled());
    }

    @Test
    void getForAutonomy_returnsRecentFailuresMaxTen() {
        BlockPos pos = new BlockPos(0, 64, 0);
        // Record 15 failures; only the 10 most recent should appear
        for (int i = 0; i < 15; i++) {
            facade.recordFailure("skill_" + i, "reason_" + i, pos, 100L + i);
        }

        AutonomyMemory auto = facade.getForAutonomy();

        assertEquals(10, auto.recentFailures().size());
        // Most recent first (sorted by tick descending)
        assertEquals("skill_14", auto.recentFailures().get(0).skill());
        assertEquals("skill_5", auto.recentFailures().get(9).skill());
    }

    @Test
    void getForAutonomy_returnsTopSkillStats() {
        // Record outcomes for 12 skills; only top 10 by total trials should appear
        for (int i = 0; i < 12; i++) {
            int trials = 12 - i; // skill_0 has most trials
            for (int t = 0; t < trials; t++) {
                facade.recordSkillOutcome("skill_" + i, t % 2 == 0, 100);
            }
        }

        AutonomyMemory auto = facade.getForAutonomy();

        assertTrue(auto.topSkillStats().size() <= 10);
        // skill_0 (12 trials) and skill_1 (11 trials) should be present
        assertTrue(auto.topSkillStats().containsKey("skill_0"));
        assertTrue(auto.topSkillStats().containsKey("skill_1"));
    }

    @Test
    void getForAutonomy_returnsBorrowedItems() {
        facade.recordBorrowed("diamond", 3, 100L);
        facade.recordBorrowed("iron_ingot", 5, 200L);

        AutonomyMemory auto = facade.getForAutonomy();

        assertEquals(2, auto.borrowedItems().size());
        assertEquals(3, auto.borrowedItems().get("diamond"));
        assertEquals(5, auto.borrowedItems().get("iron_ingot"));
    }

    // ═══════════════════════════════════════════════════════════════════════
    // getForDialogue
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void getForDialogue_returnsActivePromisesAndTone() {
        facade.recordPromise("find shelter", 100L);
        facade.recordPreference("tone", "polite");

        DialogueMemory dialogue = facade.getForDialogue();

        assertEquals(1, dialogue.activePromises().size());
        assertTrue(dialogue.activePromises().contains("find shelter"));
        assertEquals("polite", dialogue.tone());
    }

    @Test
    void getForDialogue_returnsDefaultToneWhenNotSet() {
        DialogueMemory dialogue = facade.getForDialogue();

        assertEquals("friendly", dialogue.tone());
        assertEquals("normal", dialogue.verbosity());
        assertEquals("", dialogue.lastReflection());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // unfulfilledPromises
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void unfulfilledPromises_returnsOnlyUnfulfilled() {
        facade.recordPromise("task A", 100L);
        facade.recordPromise("task B", 200L);
        facade.recordPromise("task C", 300L);
        facade.fulfillPromise("task B", 400L);

        var unfulfilled = facade.unfulfilledPromises();

        assertEquals(2, unfulfilled.size());
        assertTrue(unfulfilled.stream().anyMatch(p -> p.text().equals("task A")));
        assertTrue(unfulfilled.stream().anyMatch(p -> p.text().equals("task C")));
        assertTrue(unfulfilled.stream().noneMatch(p -> p.text().equals("task B")));
    }

    @Test
    void unfulfilledPromises_returnsEmptyWhenAllFulfilled() {
        facade.recordPromise("task A", 100L);
        facade.recordPromise("task B", 200L);
        facade.fulfillPromise("task A", 300L);
        facade.fulfillPromise("task B", 400L);

        var unfulfilled = facade.unfulfilledPromises();

        assertTrue(unfulfilled.isEmpty());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // skillSuccessRate
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void skillSuccessRate_returnsHalfForUnknownSkill() {
        float rate = facade.skillSuccessRate("nonexistent_skill");

        assertEquals(0.5f, rate, 0.001f);
    }

    @Test
    void skillSuccessRate_returnsCorrectRateAfterRecording() {
        facade.recordSkillOutcome("mining", true, 100);
        facade.recordSkillOutcome("mining", true, 100);
        facade.recordSkillOutcome("mining", false, 100);

        float rate = facade.skillSuccessRate("mining");

        // 2 successes / 3 total = 0.6667
        assertEquals(2.0f / 3.0f, rate, 0.001f);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // skillAvgDuration
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    void skillAvgDuration_returns200ForUnknownSkill() {
        int duration = facade.skillAvgDuration("nonexistent_skill");

        assertEquals(200, duration);
    }

    @Test
    void skillAvgDuration_returnsCorrectAvgAfterRecording() {
        facade.recordSkillOutcome("building", true, 100);
        facade.recordSkillOutcome("building", false, 300);

        int avg = facade.skillAvgDuration("building");

        // (100 + 300) / 2 = 200
        assertEquals(200, avg);
    }

    @Test
    void skillAvgDuration_returnsCorrectAvgWithMultipleRecordings() {
        facade.recordSkillOutcome("farming", true, 60);
        facade.recordSkillOutcome("farming", true, 120);
        facade.recordSkillOutcome("farming", false, 180);

        int avg = facade.skillAvgDuration("farming");

        // (60 + 120 + 180) / 3 = 120
        assertEquals(120, avg);
    }
}
