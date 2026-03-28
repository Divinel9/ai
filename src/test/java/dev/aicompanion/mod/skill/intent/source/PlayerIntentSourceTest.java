package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.*;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PlayerIntentSource}.
 * Pure model tests: no Minecraft bootstrap required.
 */
class PlayerIntentSourceTest {

    private final PlayerIntentSource source = new PlayerIntentSource();

    // ── generateCandidates ────────────────────────────────────────────────

    @Test
    void generateCandidates_returnsEmptyList() {
        IntentSourceContext ctx = buildContext();
        List<IntentCandidate> candidates = source.generateCandidates(ctx);
        assertNotNull(candidates);
        assertTrue(candidates.isEmpty(), "Player intents use instant insert, so generateCandidates should return empty");
    }

    // ── fromImmediateRoute ────────────────────────────────────────────────

    @Test
    void fromImmediateRoute_createsCorrectIntent() {
        Intent intent = PlayerIntentSource.fromImmediateRoute("goto", "{\"x\":10}", "go to 10", 1000L);

        assertEquals(IntentType.PLAYER_COMMAND, intent.type());
        assertEquals("goto", intent.skillName());
        assertEquals("{\"x\":10}", intent.args());
        assertEquals("player: go to 10", intent.description());
        assertEquals("go to 10", intent.originalText());
        assertEquals(ControlArbiter.Priority.PLAYER_CMD, intent.priority());
        assertEquals(1000L, intent.createdTick());
        assertEquals(7000L, intent.expirationTick());
    }

    @Test
    void fromImmediateRoute_scoreHasMaxPlayerPriority() {
        Intent intent = PlayerIntentSource.fromImmediateRoute("goto", null, "go", 0L);
        IntentScore score = intent.score();

        assertEquals(1.0f, score.playerPriorityModifier());
        assertEquals(1.0f, score.urgency());
        assertEquals(1.0f, score.feasibility());
    }

    // ── fromFallbackRoute ─────────────────────────────────────────────────

    @Test
    void fromFallbackRoute_createsCorrectIntent() {
        Intent intent = PlayerIntentSource.fromFallbackRoute("build me a house", 500L);

        assertEquals(IntentType.PLAYER_COMMAND, intent.type());
        assertNull(intent.skillName(), "Fallback route needs LLM planning, so no skill yet");
        assertTrue(intent.description().contains("needs planning"));
        assertEquals("build me a house", intent.originalText());
        assertEquals(ControlArbiter.Priority.PLAYER_CMD, intent.priority());
        assertEquals(500L, intent.createdTick());
        assertEquals(6500L, intent.expirationTick());
    }

    @Test
    void fromFallbackRoute_scoreHasLowerFeasibility() {
        Intent intent = PlayerIntentSource.fromFallbackRoute("complex task", 0L);
        // Fallback feasibility is 0.8f vs immediate's 1.0f
        assertEquals(0.8f, intent.score().feasibility());
    }

    // ── speechOnly ────────────────────────────────────────────────────────

    @Test
    void speechOnly_createsIntentWithSpeakSkill() {
        Intent intent = PlayerIntentSource.speechOnly("hello friend", 200L);

        assertEquals(IntentType.PLAYER_COMMAND, intent.type());
        assertEquals("speak", intent.skillName());
        assertTrue(intent.description().contains("speech-only"));
        assertEquals("hello friend", intent.originalText());
        assertEquals(ControlArbiter.Priority.PLAYER_CMD, intent.priority());
    }

    @Test
    void speechOnly_hasShorterExpiration() {
        Intent intent = PlayerIntentSource.speechOnly("hello", 200L);
        // Speech-only expires in 600 ticks (30 seconds) vs 6000 for normal commands
        assertEquals(800L, intent.expirationTick());
    }

    // ── type / name / isActive ────────────────────────────────────────────

    @Test
    void type_returnsPlayerCommand() {
        assertEquals(IntentType.PLAYER_COMMAND, source.type());
    }

    @Test
    void name_returnsPlayerIntentSource() {
        assertEquals("PlayerIntentSource", source.name());
    }

    @Test
    void isActive_defaultsToTrue() {
        assertTrue(source.isActive());
    }

    @Test
    void isActive_canBeToggled() {
        source.setActive(false);
        assertFalse(source.isActive());
        source.setActive(true);
        assertTrue(source.isActive());
    }

    // ── Helper ────────────────────────────────────────────────────────────

    private static IntentSourceContext buildContext() {
        return new IntentSourceContext(
                null, null, List.of(),
                1000L, true, 5.0, true,
                20f, 20f, 20,
                10, false, 0,
                "plains", "overworld");
    }
}
