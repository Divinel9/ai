package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link AutonomousIntentSource}.
 * Pure model tests: no Minecraft bootstrap required.
 */
class AutonomousIntentSourceTest {

    private AutonomousIntentSource source;

    @BeforeEach
    void setUp() {
        source = new AutonomousIntentSource();
    }

    // ── Low health generates eat candidate ────────────────────────────────

    @Test
    void lowHealth_generatesEatCandidate() {
        // health between 30%~60% of max triggers autonomous eat
        // 20 * 0.6 = 12, 20 * 0.3 = 6 → health must be > 6 and < 12
        IntentSourceContext ctx = buildContext(
                10f, 20f, 20, true, 5.0, true, false, 0, 10, 5000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate eat = candidates.stream()
                .filter(c -> "eat".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(eat, "Low health should generate autonomous eat candidate");
        assertEquals(GoalCategory.SURVIVAL, eat.intent().goalCategory());
        assertEquals(IntentType.AUTONOMOUS, eat.intent().type());
    }

    // ── Low inventory generates organize candidate ────────────────────────

    @Test
    void lowInventory_generatesOrganizeCandidate() {
        // inventoryEmptySlots < 5 triggers organize
        IntentSourceContext ctx = buildContext(
                20f, 20f, 20, true, 5.0, true, false, 0, 3, 5000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate organize = candidates.stream()
                .filter(c -> "store".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(organize, "Low inventory should generate organize candidate");
        assertEquals(GoalCategory.ORGANIZE, organize.intent().goalCategory());
    }

    // ── Night + player nearby generates light_area candidate ──────────────

    @Test
    void nightAndPlayerNearby_generatesLightAreaCandidate() {
        // isDaytime=false, playerNearby=true, playerDistance < 20
        IntentSourceContext ctx = buildContext(
                20f, 20f, 20, true, 10.0, false, false, 0, 10, 5000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate light = candidates.stream()
                .filter(c -> "light_area".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(light, "Night + player nearby should generate light_area candidate");
        assertEquals(GoalCategory.LIGHT_SAFETY, light.intent().goalCategory());
    }

    // ── Player far away generates explore candidate ───────────────────────

    @Test
    void playerFarAway_generatesExploreCandidate() {
        // playerNearby=false, no hostiles, cooldown expired (tick > 2400 from initial -2400)
        IntentSourceContext ctx = buildContext(
                20f, 20f, 20, false, 50.0, true, false, 0, 10, 5000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate explore = candidates.stream()
                .filter(c -> "explore".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(explore, "Player far away should generate explore candidate");
        assertEquals(GoalCategory.EXPLORE, explore.intent().goalCategory());
    }

    // ── Player nearby generates follow candidate ──────────────────────────

    @Test
    void playerNearby_generatesFollowCandidate() {
        // playerNearby=true, no hostiles, playerDistance between 8 and 30
        IntentSourceContext ctx = buildContext(
                20f, 20f, 20, true, 15.0, true, false, 0, 10, 5000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate follow = candidates.stream()
                .filter(c -> "follow".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(follow, "Player nearby (8~30 distance) should generate follow candidate");
        assertEquals(GoalCategory.ASSIST_PLAYER, follow.intent().goalCategory());
    }

    // ── Night + hostiles generates regroup candidate ──────────────────────

    @Test
    void nightWithHostiles_generatesRegroupCandidate() {
        // isDaytime=false, hasHostiles=true, hostileCount >= 2
        IntentSourceContext ctx = buildContext(
                20f, 20f, 20, true, 5.0, false, true, 3, 10, 5000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate regroup = candidates.stream()
                .filter(c -> "goto".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(regroup, "Night + hostiles should generate regroup candidate");
        assertEquals(GoalCategory.REGROUP, regroup.intent().goalCategory());
    }

    // ── Max candidates is bounded to 5 ───────────────────────────────────

    @Test
    void maxCandidates_isBoundedTo5() {
        // Trigger as many conditions as possible:
        // low health + low hunger + low inventory + night + player nearby close + hostiles
        IntentSourceContext ctx = buildContext(
                10f, 20f, 5, true, 10.0, false, true, 3, 3, 5000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        assertTrue(candidates.size() <= 5,
                "Candidates should be bounded to MAX_CANDIDATES=5, got " + candidates.size());
    }

    // ── type ──────────────────────────────────────────────────────────────

    @Test
    void type_returnsAutonomous() {
        assertEquals(IntentType.AUTONOMOUS, source.type());
    }

    @Test
    void name_returnsAutonomousIntentSource() {
        assertEquals("AutonomousIntentSource", source.name());
    }

    @Test
    void isActive_defaultsToTrue() {
        assertTrue(source.isActive());
    }

    @Test
    void cooldownTicks_returns40() {
        assertEquals(40, source.cooldownTicks());
    }

    // ── Explore cooldown prevents repeated generation ─────────────────────

    @Test
    void exploreCooldown_preventsRepeatedGeneration() {
        IntentSourceContext ctx1 = buildContext(
                20f, 20f, 20, false, 50.0, true, false, 0, 10, 5000L);
        source.generateCandidates(ctx1); // sets lastExploreIntentTick = 5000

        // Within cooldown (2400 ticks)
        IntentSourceContext ctx2 = buildContext(
                20f, 20f, 20, false, 50.0, true, false, 0, 10, 6000L);
        List<IntentCandidate> second = source.generateCandidates(ctx2);
        boolean hasExplore = second.stream().anyMatch(c -> "explore".equals(c.intent().skillName()));
        assertFalse(hasExplore, "Explore should be on cooldown");
    }

    // ── Helper ────────────────────────────────────────────────────────────

    private static IntentSourceContext buildContext(
            float health, float maxHealth, int foodLevel,
            boolean playerNearby, double playerDistance, boolean isDaytime,
            boolean hasHostiles, int hostileCount,
            int inventoryEmptySlots, long tick) {
        return new IntentSourceContext(
                null, null, List.of(),
                tick, playerNearby, playerDistance, isDaytime,
                health, maxHealth, foodLevel,
                inventoryEmptySlots, hasHostiles, hostileCount,
                "plains", "overworld");
    }
}
