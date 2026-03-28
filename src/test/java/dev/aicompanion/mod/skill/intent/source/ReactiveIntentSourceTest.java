package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.HotState;
import dev.aicompanion.mod.skill.SharedTruth;
import dev.aicompanion.mod.skill.intent.*;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ReactiveIntentSource}.
 * Pure model tests: no Minecraft bootstrap required.
 */
class ReactiveIntentSourceTest {

    private final ReactiveIntentSource source = new ReactiveIntentSource();

    // ── No danger → empty ─────────────────────────────────────────────────

    @Test
    void noDanger_returnsEmptyCandidates() {
        IntentSourceContext ctx = buildContext(20f, 20f, 20, false, 0, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);
        assertTrue(candidates.isEmpty());
    }

    // ── Critical health → eat intent ──────────────────────────────────────

    @Test
    void criticalHealth_generatesEatIntentWithHighUrgency() {
        // health < 6.0 is critical
        IntentSourceContext ctx = buildContext(4f, 20f, 20, false, 0, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        assertFalse(candidates.isEmpty());
        IntentCandidate eat = candidates.stream()
                .filter(c -> "eat".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(eat, "Critical health should generate eat intent");
        assertEquals(0.95f, eat.score().urgency(), 0.001f);
        assertEquals(GoalCategory.SURVIVAL, eat.intent().goalCategory());
        assertEquals(ControlArbiter.Priority.SAFETY, eat.intent().priority());
    }

    // ── Low health → eat intent ───────────────────────────────────────────

    @Test
    void lowHealth_generatesEatIntentWithModerateUrgency() {
        // health 6.0~10.0 is low but not critical
        IntentSourceContext ctx = buildContext(8f, 20f, 20, false, 0, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate eat = candidates.stream()
                .filter(c -> "eat".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(eat);
        assertEquals(0.6f, eat.score().urgency(), 0.001f);
    }

    // ── Critical hunger → eat intent ──────────────────────────────────────

    @Test
    void criticalHunger_generatesEatIntent() {
        // foodLevel < 6 is critical hunger
        IntentSourceContext ctx = buildContext(20f, 20f, 4, false, 0, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate eat = candidates.stream()
                .filter(c -> "eat".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(eat, "Critical hunger should generate eat intent");
        assertEquals(0.7f, eat.score().urgency(), 0.001f);
    }

    // ── Many hostiles → flee intent ───────────────────────────────────────

    @Test
    void manyHostiles_generatesFleeIntent() {
        // hostileCount >= 3 triggers flee
        IntentSourceContext ctx = buildContext(20f, 20f, 20, true, 4, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate flee = candidates.stream()
                .filter(c -> "flee".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(flee, "Many hostiles should generate flee intent");
        assertEquals(GoalCategory.SURVIVAL, flee.intent().goalCategory());
        assertEquals(ControlArbiter.Priority.SAFETY, flee.intent().priority());
        assertEquals("hostile_group", flee.intent().threatType());
    }

    // ── Critical health + hostiles → flee intent ──────────────────────────

    @Test
    void criticalHealthWithHostiles_generatesFleeIntent() {
        // Critical health (< 6.0) + hasHostilesNearby → flee
        IntentSourceContext ctx = buildContext(4f, 20f, 20, true, 1, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        boolean hasFlee = candidates.stream()
                .anyMatch(c -> "flee".equals(c.intent().skillName()));
        assertTrue(hasFlee, "Critical health with hostiles should generate flee");
    }

    // ── Flee cooldown prevents spam ───────────────────────────────────────

    @Test
    void fleeCooldown_preventsSpam() {
        // First call at tick 1000 — should produce flee
        IntentSourceContext ctx1 = buildContext(20f, 20f, 20, true, 5, 1000L);
        List<IntentCandidate> first = source.generateCandidates(ctx1);
        assertTrue(first.stream().anyMatch(c -> "flee".equals(c.intent().skillName())));

        // Second call at tick 1050 — within cooldown (100 ticks), should NOT produce flee from hostile threshold
        // (note: we use a fresh source instance to control cooldown properly)
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctxA = buildContext(20f, 20f, 20, true, 5, 1000L);
        src.generateCandidates(ctxA); // sets lastFleeIntentTick = 1000

        IntentSourceContext ctxB = buildContext(20f, 20f, 20, true, 5, 1050L);
        List<IntentCandidate> second = src.generateCandidates(ctxB);
        // No flee from hostile threshold (cooldown), and no critical health flee
        boolean hasFlee = second.stream().anyMatch(c -> "flee".equals(c.intent().skillName()));
        assertFalse(hasFlee, "Flee should be on cooldown");
    }

    @Test
    void fleeCooldown_allowsFleeAfterCooldownExpires() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContext(20f, 20f, 20, true, 5, 1000L);
        src.generateCandidates(ctx1); // sets lastFleeIntentTick = 1000

        // After cooldown (100 ticks)
        IntentSourceContext ctx2 = buildContext(20f, 20f, 20, true, 5, 1200L);
        List<IntentCandidate> result = src.generateCandidates(ctx2);
        boolean hasFlee = result.stream().anyMatch(c -> "flee".equals(c.intent().skillName()));
        assertTrue(hasFlee, "Flee should be allowed after cooldown expires");
    }

    // ── type ──────────────────────────────────────────────────────────────

    @Test
    void type_returnsSurvivalReflex() {
        assertEquals(IntentType.SURVIVAL_REFLEX, source.type());
    }

    @Test
    void name_returnsReactiveIntentSource() {
        assertEquals("ReactiveIntentSource", source.name());
    }

    @Test
    void cooldownTicks_returns10() {
        assertEquals(10, source.cooldownTicks());
    }

    // ── Eat intent evidence includes health/hunger info ───────────────────

    @Test
    void eatIntent_evidenceContainsHealthInfo() {
        IntentSourceContext ctx = buildContext(4f, 20f, 20, false, 0, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate eat = candidates.stream()
                .filter(c -> "eat".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(eat);
        assertTrue(eat.evidence().stream().anyMatch(e -> e.contains("health=")));
    }

    // ── 4. 단독 적 방어 (1~2마리, 체력 양호) ─────────────────────────────

    @Test
    void fewHostiles_healthyCompanion_generatesDefendIntent() {
        // hostileCount 1~2, health > 10 → defend
        IntentSourceContext ctx = buildContext(20f, 20f, 20, true, 2, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate defend = candidates.stream()
                .filter(c -> "defend".equals(c.intent().skillName())
                        && "hostile_nearby".equals(c.intent().threatType()))
                .findFirst().orElse(null);
        assertNotNull(defend, "1-2 hostiles with healthy companion should generate defend intent");
        assertEquals(GoalCategory.SURVIVAL, defend.intent().goalCategory());
        assertEquals(ControlArbiter.Priority.REACTIVE, defend.intent().priority());
    }

    @Test
    void fewHostiles_lowHealth_doesNotGenerateDefend() {
        // hostileCount=2 but health < 10 → no defend (should flee instead)
        IntentSourceContext ctx = buildContext(8f, 20f, 20, true, 2, 1000L);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        boolean hasDefendHostileNearby = candidates.stream()
                .anyMatch(c -> "defend".equals(c.intent().skillName())
                        && "hostile_nearby".equals(c.intent().threatType()));
        assertFalse(hasDefendHostileNearby, "Low health companion should not defend, should eat/flee");
    }

    @Test
    void defendCooldown_preventsSpam() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContext(20f, 20f, 20, true, 2, 1000L);
        List<IntentCandidate> first = src.generateCandidates(ctx1);
        assertTrue(first.stream().anyMatch(c -> "defend".equals(c.intent().skillName())
                && "hostile_nearby".equals(c.intent().threatType())));

        // Within cooldown (60 ticks)
        IntentSourceContext ctx2 = buildContext(20f, 20f, 20, true, 2, 1030L);
        List<IntentCandidate> second = src.generateCandidates(ctx2);
        boolean hasDefend = second.stream().anyMatch(c -> "defend".equals(c.intent().skillName())
                && "hostile_nearby".equals(c.intent().threatType()));
        assertFalse(hasDefend, "Defend should be on cooldown");
    }

    @Test
    void defendCooldown_allowsAfterExpiry() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContext(20f, 20f, 20, true, 2, 1000L);
        src.generateCandidates(ctx1);

        IntentSourceContext ctx2 = buildContext(20f, 20f, 20, true, 2, 1100L);
        List<IntentCandidate> result = src.generateCandidates(ctx2);
        boolean hasDefend = result.stream().anyMatch(c -> "defend".equals(c.intent().skillName())
                && "hostile_nearby".equals(c.intent().threatType()));
        assertTrue(hasDefend, "Defend should be allowed after cooldown expires");
    }

    // ── 6. 밤 + 적 → 복귀 경고 ─────────────────────────────────────────

    @Test
    void nightWithHostiles_generatesRetreatIntent() {
        IntentSourceContext ctx = buildContextFull(20f, 20f, 20, true, 2, 1000L,
                false, true, 5.0, 10, "plains");
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate retreat = candidates.stream()
                .filter(c -> "goto".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(retreat, "Night + hostiles should generate goto_home intent");
        assertEquals(GoalCategory.REGROUP, retreat.intent().goalCategory());
        assertEquals(ControlArbiter.Priority.REACTIVE, retreat.intent().priority());
    }

    @Test
    void dayWithHostiles_doesNotGenerateRetreat() {
        // Daytime + hostiles → no retreat
        IntentSourceContext ctx = buildContextFull(20f, 20f, 20, true, 2, 1000L,
                true, true, 5.0, 10, "plains");
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        boolean hasRetreat = candidates.stream()
                .anyMatch(c -> "goto".equals(c.intent().skillName()));
        assertFalse(hasRetreat, "Daytime should not generate retreat intent");
    }

    @Test
    void nightRetreatCooldown_preventsSpam() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContextFull(20f, 20f, 20, true, 2, 1000L,
                false, true, 5.0, 10, "plains");
        List<IntentCandidate> first = src.generateCandidates(ctx1);
        assertTrue(first.stream().anyMatch(c -> "goto".equals(c.intent().skillName())));

        // Within cooldown (600 ticks)
        IntentSourceContext ctx2 = buildContextFull(20f, 20f, 20, true, 2, 1300L,
                false, true, 5.0, 10, "plains");
        List<IntentCandidate> second = src.generateCandidates(ctx2);
        boolean hasRetreat = second.stream().anyMatch(c -> "goto".equals(c.intent().skillName()));
        assertFalse(hasRetreat, "Night retreat should be on cooldown");
    }

    // ── 7. 플레이어 근처 전투 지원 ──────────────────────────────────────

    @Test
    void playerNearbyWithHostiles_generatesAssistIntent() {
        // playerNearby=true, playerDistance<15, hostiles present, sharedTruth not null
        IntentSourceContext ctx = buildContextWithSharedTruth(20f, 20f, 20, true, 2, 1000L,
                true, true, 10.0);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate assist = candidates.stream()
                .filter(c -> "defend".equals(c.intent().skillName())
                        && GoalCategory.ASSIST_PLAYER.equals(c.intent().goalCategory()))
                .findFirst().orElse(null);
        assertNotNull(assist, "Player nearby + hostiles should generate assist intent");
        assertEquals(ControlArbiter.Priority.REACTIVE, assist.intent().priority());
    }

    @Test
    void playerFarAway_doesNotGenerateAssist() {
        // playerDistance > 15 → no assist
        IntentSourceContext ctx = buildContextWithSharedTruth(20f, 20f, 20, true, 2, 1000L,
                true, true, 20.0);
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        boolean hasAssist = candidates.stream()
                .anyMatch(c -> GoalCategory.ASSIST_PLAYER.equals(c.intent().goalCategory()));
        assertFalse(hasAssist, "Player too far should not generate assist intent");
    }

    @Test
    void playerAssistCooldown_preventsSpam() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContextWithSharedTruth(20f, 20f, 20, true, 2, 1000L,
                true, true, 10.0);
        src.generateCandidates(ctx1);

        // Within cooldown (200 ticks)
        IntentSourceContext ctx2 = buildContextWithSharedTruth(20f, 20f, 20, true, 2, 1100L,
                true, true, 10.0);
        List<IntentCandidate> second = src.generateCandidates(ctx2);
        boolean hasAssist = second.stream()
                .anyMatch(c -> GoalCategory.ASSIST_PLAYER.equals(c.intent().goalCategory()));
        assertFalse(hasAssist, "Player assist should be on cooldown");
    }

    // ── 8. 낙하 감지 (previousY 추적) ────────────────────────────────────

    @Test
    void fallingDetected_generatesStopIntent() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        // First tick at Y=70
        IntentSourceContext ctx1 = buildContextWithHotState(20f, 20f, 20, false, 0, 1000L,
                0, 70, 0, "[equipped] hand=diamond_sword(80%)", 10);
        src.generateCandidates(ctx1); // sets previousY = 70

        // Second tick at Y=65 (fell 5 blocks)
        IntentSourceContext ctx2 = buildContextWithHotState(20f, 20f, 20, false, 0, 1050L,
                0, 65, 0, "[equipped] hand=diamond_sword(80%)", 10);
        List<IntentCandidate> candidates = src.generateCandidates(ctx2);

        IntentCandidate fall = candidates.stream()
                .filter(c -> "stay".equals(c.intent().skillName())
                        && "falling".equals(c.intent().threatType()))
                .findFirst().orElse(null);
        assertNotNull(fall, "Y decrease > 1 should generate fall danger / stop intent");
        assertEquals(GoalCategory.SURVIVAL, fall.intent().goalCategory());
        assertEquals(ControlArbiter.Priority.SAFETY, fall.intent().priority());
    }

    @Test
    void noFalling_doesNotGenerateStopIntent() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        // First tick at Y=70
        IntentSourceContext ctx1 = buildContextWithHotState(20f, 20f, 20, false, 0, 1000L,
                0, 70, 0, "", 10);
        src.generateCandidates(ctx1);

        // Second tick at same Y or slightly lower (within 1 block)
        IntentSourceContext ctx2 = buildContextWithHotState(20f, 20f, 20, false, 0, 1050L,
                0, 69, 0, "", 10);
        List<IntentCandidate> candidates = src.generateCandidates(ctx2);

        boolean hasFall = candidates.stream()
                .anyMatch(c -> "falling".equals(c.intent().threatType()));
        assertFalse(hasFall, "Y decrease of 1 should not trigger fall detection");
    }

    @Test
    void fallCooldown_preventsSpam() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        // Set previousY=70
        IntentSourceContext ctx1 = buildContextWithHotState(20f, 20f, 20, false, 0, 1000L,
                0, 70, 0, "", 10);
        src.generateCandidates(ctx1);

        // Fall to Y=65 at tick 1010
        IntentSourceContext ctx2 = buildContextWithHotState(20f, 20f, 20, false, 0, 1010L,
                0, 65, 0, "", 10);
        List<IntentCandidate> first = src.generateCandidates(ctx2);
        assertTrue(first.stream().anyMatch(c -> "falling".equals(c.intent().threatType())));

        // Fall further to Y=60 at tick 1020 (within 40-tick cooldown)
        IntentSourceContext ctx3 = buildContextWithHotState(20f, 20f, 20, false, 0, 1020L,
                0, 60, 0, "", 10);
        List<IntentCandidate> second = src.generateCandidates(ctx3);
        boolean hasFall = second.stream()
                .anyMatch(c -> "falling".equals(c.intent().threatType()));
        assertFalse(hasFall, "Fall warn should be on cooldown");
    }

    // ── 10. 도구 내구도 경고 ────────────────────────────────────────────

    @Test
    void lowToolDurability_generatesEquipIntent() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx = buildContextWithHotState(20f, 20f, 20, false, 0, 1000L,
                0, 70, 0, "[equipped] hand=diamond_pickaxe(5%)", 10);
        List<IntentCandidate> candidates = src.generateCandidates(ctx);

        IntentCandidate tool = candidates.stream()
                .filter(c -> "equip_best_weapon".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(tool, "Tool at 5% durability should generate equip_best_weapon intent");
        assertEquals(GoalCategory.SUPPLY, tool.intent().goalCategory());
    }

    @Test
    void healthyToolDurability_doesNotGenerateEquipIntent() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx = buildContextWithHotState(20f, 20f, 20, false, 0, 1000L,
                0, 70, 0, "[equipped] hand=diamond_pickaxe(50%)", 10);
        List<IntentCandidate> candidates = src.generateCandidates(ctx);

        boolean hasToolWarn = candidates.stream()
                .anyMatch(c -> "equip_best_weapon".equals(c.intent().skillName()));
        assertFalse(hasToolWarn, "Tool at 50% should not trigger durability warning");
    }

    @Test
    void toolDurabilityCooldown_preventsSpam() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContextWithHotState(20f, 20f, 20, false, 0, 1000L,
                0, 70, 0, "[equipped] hand=diamond_pickaxe(5%)", 10);
        src.generateCandidates(ctx1);

        // Within cooldown (400 ticks)
        IntentSourceContext ctx2 = buildContextWithHotState(20f, 20f, 20, false, 0, 1200L,
                0, 70, 0, "[equipped] hand=diamond_pickaxe(5%)", 10);
        List<IntentCandidate> second = src.generateCandidates(ctx2);
        boolean hasToolWarn = second.stream()
                .anyMatch(c -> "equip_best_weapon".equals(c.intent().skillName()));
        assertFalse(hasToolWarn, "Tool durability warn should be on cooldown");
    }

    // ── 11. 인벤토리 가득 참 경고 ───────────────────────────────────────

    @Test
    void inventoryFull_generatesStoreIntent() {
        // inventoryEmptySlots=1 (< 2 threshold)
        IntentSourceContext ctx = buildContextFull(20f, 20f, 20, false, 0, 1000L,
                true, true, 5.0, 1, "plains");
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        IntentCandidate store = candidates.stream()
                .filter(c -> "store".equals(c.intent().skillName()))
                .findFirst().orElse(null);
        assertNotNull(store, "Inventory with <2 free slots should generate store_items intent");
        assertEquals(GoalCategory.ORGANIZE, store.intent().goalCategory());
        assertEquals(ControlArbiter.Priority.IDLE, store.intent().priority());
    }

    @Test
    void inventoryHasSpace_doesNotGenerateStoreIntent() {
        // inventoryEmptySlots=10 (plenty of space)
        IntentSourceContext ctx = buildContextFull(20f, 20f, 20, false, 0, 1000L,
                true, true, 5.0, 10, "plains");
        List<IntentCandidate> candidates = source.generateCandidates(ctx);

        boolean hasStore = candidates.stream()
                .anyMatch(c -> "store".equals(c.intent().skillName()));
        assertFalse(hasStore, "Inventory with plenty of space should not trigger store warning");
    }

    @Test
    void inventoryFullCooldown_preventsSpam() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContextFull(20f, 20f, 20, false, 0, 1000L,
                true, true, 5.0, 0, "plains");
        src.generateCandidates(ctx1);

        // Within cooldown (600 ticks)
        IntentSourceContext ctx2 = buildContextFull(20f, 20f, 20, false, 0, 1300L,
                true, true, 5.0, 0, "plains");
        List<IntentCandidate> second = src.generateCandidates(ctx2);
        boolean hasStore = second.stream()
                .anyMatch(c -> "store".equals(c.intent().skillName()));
        assertFalse(hasStore, "Inventory full warn should be on cooldown");
    }

    // ── Eat cooldown test ───────────────────────────────────────────────

    @Test
    void eatCooldown_preventsSpam() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContext(4f, 20f, 20, false, 0, 1000L);
        List<IntentCandidate> first = src.generateCandidates(ctx1);
        assertTrue(first.stream().anyMatch(c -> "eat".equals(c.intent().skillName())));

        // Within cooldown (200 ticks)
        IntentSourceContext ctx2 = buildContext(4f, 20f, 20, false, 0, 1100L);
        List<IntentCandidate> second = src.generateCandidates(ctx2);
        boolean hasEat = second.stream().anyMatch(c -> "eat".equals(c.intent().skillName()));
        assertFalse(hasEat, "Eat should be on cooldown");
    }

    @Test
    void eatCooldown_allowsAfterExpiry() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx1 = buildContext(4f, 20f, 20, false, 0, 1000L);
        src.generateCandidates(ctx1);

        IntentSourceContext ctx2 = buildContext(4f, 20f, 20, false, 0, 1300L);
        List<IntentCandidate> result = src.generateCandidates(ctx2);
        boolean hasEat = result.stream().anyMatch(c -> "eat".equals(c.intent().skillName()));
        assertTrue(hasEat, "Eat should be allowed after cooldown expires");
    }

    // ── Lava biome fluid danger ─────────────────────────────────────────

    @Test
    void lavaBiome_generatesFluidDangerIntent() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx = buildContextWithHotStateBiome(20f, 20f, 20, false, 0, 1000L,
                0, 70, 0, "", 10, "basalt_deltas");
        List<IntentCandidate> candidates = src.generateCandidates(ctx);

        IntentCandidate fluid = candidates.stream()
                .filter(c -> "fluid_hazard".equals(c.intent().threatType()))
                .findFirst().orElse(null);
        assertNotNull(fluid, "Lava biome should generate fluid_hazard flee intent");
        assertEquals("flee", fluid.intent().skillName());
    }

    @Test
    void normalBiome_doesNotGenerateFluidDanger() {
        ReactiveIntentSource src = new ReactiveIntentSource();
        IntentSourceContext ctx = buildContextWithHotStateBiome(20f, 20f, 20, false, 0, 1000L,
                0, 70, 0, "", 10, "plains");
        List<IntentCandidate> candidates = src.generateCandidates(ctx);

        boolean hasFluid = candidates.stream()
                .anyMatch(c -> "fluid_hazard".equals(c.intent().threatType()));
        assertFalse(hasFluid, "Normal biome should not trigger fluid danger");
    }

    // ── Helper ────────────────────────────────────────────────────────────

    /**
     * Build IntentSourceContext with configurable health/hunger/hostiles.
     * HotState and SharedTruth are null since ReactiveIntentSource only reads
     * the primitive fields from context.
     */
    private static IntentSourceContext buildContext(float health, float maxHealth, int foodLevel,
                                                    boolean hasHostiles, int hostileCount, long tick) {
        return new IntentSourceContext(
                null, null, List.of(),
                tick, true, 5.0, true,
                health, maxHealth, foodLevel,
                10, hasHostiles, hostileCount,
                "plains", "overworld");
    }

    /**
     * Build IntentSourceContext with full control over daytime, playerNearby, playerDistance,
     * inventoryEmptySlots, and biome.
     */
    private static IntentSourceContext buildContextFull(float health, float maxHealth, int foodLevel,
                                                        boolean hasHostiles, int hostileCount, long tick,
                                                        boolean isDaytime, boolean playerNearby,
                                                        double playerDistance, int inventoryEmptySlots,
                                                        String biome) {
        return new IntentSourceContext(
                null, null, List.of(),
                tick, playerNearby, playerDistance, isDaytime,
                health, maxHealth, foodLevel,
                inventoryEmptySlots, hasHostiles, hostileCount,
                biome, "overworld");
    }

    /**
     * Build IntentSourceContext with a SharedTruth stub (non-null) for player-assist tests.
     */
    private static IntentSourceContext buildContextWithSharedTruth(float health, float maxHealth,
                                                                    int foodLevel, boolean hasHostiles,
                                                                    int hostileCount, long tick,
                                                                    boolean isDaytime, boolean playerNearby,
                                                                    double playerDistance) {
        // SharedTruth is a record with many fields; we create a minimal stub via reflection-free approach.
        // ReactiveIntentSource only checks sharedTruth != null, so any non-null instance works.
        SharedTruth st = createMinimalSharedTruth();
        return new IntentSourceContext(
                null, st, List.of(),
                tick, playerNearby, playerDistance, isDaytime,
                health, maxHealth, foodLevel,
                10, hasHostiles, hostileCount,
                "plains", "overworld");
    }

    /**
     * Build IntentSourceContext with HotState for Y-position tracking / durability / fall tests.
     */
    private static IntentSourceContext buildContextWithHotState(float health, float maxHealth,
                                                                 int foodLevel, boolean hasHostiles,
                                                                 int hostileCount, long tick,
                                                                 int x, int y, int z,
                                                                 String inventorySummary,
                                                                 int freeSlots) {
        HotState hs = new HotState(
                x, y, z,
                "overworld", "morning", "clear", "plains",
                (int) health, (int) maxHealth, foodLevel,
                "idle", 0.0f,
                null, null,
                hostileCount, "none",
                inventorySummary, freeSlots, 0, 5,
                null, null, 0,
                x, y, z, "north", 0);
        return new IntentSourceContext(
                hs, null, List.of(),
                tick, true, 5.0, true,
                health, maxHealth, foodLevel,
                10, hasHostiles, hostileCount,
                "plains", "overworld");
    }

    /**
     * Build IntentSourceContext with HotState and custom biome for fluid danger tests.
     */
    private static IntentSourceContext buildContextWithHotStateBiome(float health, float maxHealth,
                                                                      int foodLevel, boolean hasHostiles,
                                                                      int hostileCount, long tick,
                                                                      int x, int y, int z,
                                                                      String inventorySummary,
                                                                      int freeSlots, String biome) {
        HotState hs = new HotState(
                x, y, z,
                "overworld", "morning", "clear", biome,
                (int) health, (int) maxHealth, foodLevel,
                "idle", 0.0f,
                null, null,
                hostileCount, "none",
                inventorySummary, freeSlots, 0, 5,
                null, null, 0,
                x, y, z, "north", 0);
        return new IntentSourceContext(
                hs, null, List.of(),
                tick, true, 5.0, true,
                health, maxHealth, foodLevel,
                10, hasHostiles, hostileCount,
                biome, "overworld");
    }

    /**
     * Create a minimal SharedTruth with safe defaults.
     * ReactiveIntentSource only checks sharedTruth != null.
     */
    private static SharedTruth createMinimalSharedTruth() {
        try {
            var constructors = SharedTruth.class.getConstructors();
            for (var ctor : constructors) {
                var paramTypes = ctor.getParameterTypes();
                Object[] args = new Object[paramTypes.length];
                for (int i = 0; i < paramTypes.length; i++) {
                    Class<?> t = paramTypes[i];
                    if (t == int.class) args[i] = 0;
                    else if (t == long.class) args[i] = 0L;
                    else if (t == float.class) args[i] = 0f;
                    else if (t == double.class) args[i] = 0.0;
                    else if (t == boolean.class) args[i] = false;
                    else if (t == String.class) args[i] = "";
                    else if (t == java.util.List.class) args[i] = List.of();
                    else if (t == java.util.Map.class) args[i] = java.util.Map.of();
                    else args[i] = null;
                }
                return (SharedTruth) ctor.newInstance(args);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to create minimal SharedTruth", e);
        }
        throw new RuntimeException("No constructors found for SharedTruth");
    }
}
