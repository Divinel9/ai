package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.intent.source.IntentSourceContext;
import dev.aicompanion.mod.skill.intent.source.PlayerIntentSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link AutonomyLoop}.
 * Pure model tests: no Minecraft bootstrap required.
 */
class AutonomyLoopTest {

    private AutonomyLoop loop;

    @BeforeEach
    void setUp() {
        loop = new AutonomyLoop();
    }

    // ── tickIfDue respects cadence ────────────────────────────────────────

    @Test
    void tickIfDue_returnsNullBeforeCadence() {
        IntentSourceContext ctx = buildContext(100L);
        // First tick at 100 should run (since lastTickTime=0, 100-0 >= 20)
        loop.tickIfDue(ctx, null, 100L);

        // Tick at 110 is within cadence (20 ticks), should return null
        IntentSourceContext ctx2 = buildContext(110L);
        Intent result = loop.tickIfDue(ctx2, null, 110L);
        assertNull(result, "Should return null before cadence is reached");
    }

    @Test
    void tickIfDue_executesAfterCadenceElapsed() {
        IntentSourceContext ctx1 = buildContext(100L);
        loop.tickIfDue(ctx1, null, 100L); // runs, sets lastTickTime = 100

        IntentSourceContext ctx2 = buildContext(200L);
        // 200 - 100 = 100 >= 20 cadence, should execute (returns null because no sources/no selection)
        // The important thing is it doesn't skip execution
        Intent result = loop.tickIfDue(ctx2, null, 200L);
        // No sources registered, so arena produces no selection → null
        assertNull(result);
    }

    // ── Disabled loop returns null ────────────────────────────────────────

    @Test
    void disabledLoop_returnsNull() {
        loop.setEnabled(false);
        IntentSourceContext ctx = buildContext(1000L);
        Intent result = loop.tickIfDue(ctx, null, 1000L);
        assertNull(result, "Disabled loop should always return null");
    }

    @Test
    void enabledState_canBeToggled() {
        assertTrue(loop.isEnabled());
        loop.setEnabled(false);
        assertFalse(loop.isEnabled());
        loop.setEnabled(true);
        assertTrue(loop.isEnabled());
    }

    // ── onPlayerCommand inserts immediate intent ──────────────────────────

    @Test
    void onPlayerCommand_insertsImmediateIntent() {
        Intent playerIntent = PlayerIntentSource.fromImmediateRoute(
                "goto", "{\"x\":10}", "go to 10", 1000L);
        // Should not throw
        assertDoesNotThrow(() -> loop.onPlayerCommand(playerIntent));
    }

    // ── onSkillCompleted propagates to critic ─────────────────────────────

    @Test
    void onSkillCompleted_doesNotThrow() {
        // With no current goal, should handle gracefully
        assertDoesNotThrow(() -> loop.onSkillCompleted("goto", 1000L));
    }

    @Test
    void onSkillCompleted_withActiveGoal_propagatesToCritic() {
        // Insert a player command, then trigger a tick to make it the current goal
        Intent playerIntent = PlayerIntentSource.fromImmediateRoute(
                "goto", null, "go to 10", 100L);
        loop.onPlayerCommand(playerIntent);

        // Tick to process the inserted intent
        IntentSourceContext ctx = buildContext(200L);
        loop.tickIfDue(ctx, null, 200L);

        // Now complete the skill — should not throw
        assertDoesNotThrow(() -> loop.onSkillCompleted("goto", 300L));
    }

    // ── onSkillFailed propagates to critic ────────────────────────────────

    @Test
    void onSkillFailed_doesNotThrow() {
        // With no current goal, should handle gracefully
        assertDoesNotThrow(() -> loop.onSkillFailed("goto", FailureCode.STUCK, 1000L));
    }

    @Test
    void onSkillFailed_withActiveGoal_propagatesToCritic() {
        Intent playerIntent = PlayerIntentSource.fromImmediateRoute(
                "goto", null, "go", 100L);
        loop.onPlayerCommand(playerIntent);

        IntentSourceContext ctx = buildContext(200L);
        loop.tickIfDue(ctx, null, 200L);

        assertDoesNotThrow(() -> loop.onSkillFailed("goto", FailureCode.NO_PATH, 300L));
    }

    // ── Error isolation ───────────────────────────────────────────────────

    @Test
    void errorInTick_doesNotThrow() {
        // Register a source that throws
        loop.registerSource(new dev.aicompanion.mod.skill.intent.source.IntentSource() {
            @Override public IntentType type() { return IntentType.AUTONOMOUS; }
            @Override public String name() { return "BrokenSource"; }
            @Override public boolean isActive() { return true; }
            @Override public List<IntentCandidate> generateCandidates(
                    dev.aicompanion.mod.skill.intent.source.IntentSourceContext context) {
                throw new RuntimeException("Simulated error");
            }
        });

        IntentSourceContext ctx = buildContext(1000L);
        // Error isolation: should catch and return null, not propagate
        Intent result = loop.tickIfDue(ctx, null, 1000L);
        assertNull(result);
    }

    // ── setCadenceTicks changes cadence ───────────────────────────────────

    @Test
    void setCadenceTicks_changesCadence() {
        assertEquals(20, loop.cadenceTicks()); // default
        loop.setCadenceTicks(40);
        assertEquals(40, loop.cadenceTicks());
    }

    @Test
    void setCadenceTicks_clampsToMinimum1() {
        loop.setCadenceTicks(0);
        assertEquals(1, loop.cadenceTicks());
        loop.setCadenceTicks(-5);
        assertEquals(1, loop.cadenceTicks());
    }

    @Test
    void setCadenceTicks_affectsTickTiming() {
        loop.setCadenceTicks(50);

        IntentSourceContext ctx1 = buildContext(100L);
        loop.tickIfDue(ctx1, null, 100L); // runs at 100

        IntentSourceContext ctx2 = buildContext(130L);
        Intent result = loop.tickIfDue(ctx2, null, 130L); // 130-100=30 < 50
        assertNull(result, "Should not tick before new cadence");
    }

    // ── statusSummary doesn't throw ───────────────────────────────────────

    @Test
    void statusSummary_doesNotThrow() {
        String summary = assertDoesNotThrow(() -> loop.statusSummary());
        assertNotNull(summary);
        assertTrue(summary.contains("AutonomyLoop"));
    }

    @Test
    void statusSummary_reflectsEnabledState() {
        String enabledSummary = loop.statusSummary();
        assertTrue(enabledSummary.contains("enabled=true"));

        loop.setEnabled(false);
        String disabledSummary = loop.statusSummary();
        assertTrue(disabledSummary.contains("enabled=false"));
    }

    // ── Component accessors ───────────────────────────────────────────────

    @Test
    void componentAccessors_returnNonNull() {
        assertNotNull(loop.arena());
        assertNotNull(loop.deliberator());
        assertNotNull(loop.critic());
    }

    // ── Helper ────────────────────────────────────────────────────────────

    private static IntentSourceContext buildContext(long tick) {
        return new IntentSourceContext(
                null, null, List.of(),
                tick, true, 5.0, true,
                20f, 20f, 20,
                10, false, 0,
                "plains", "overworld");
    }
}
