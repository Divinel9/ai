package dev.aicompanion.mod.eval;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.skill.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SmokeGate: replays core scenarios through the planner and verifies structural correctness.
 * <p>
 * Does NOT require a running Minecraft world or LLM calls.
 * Feeds pre-recorded LLM JSON responses through TaskPlanner.parseAndValidate()
 * and checks:
 * <ul>
 *   <li>No CRASHED skills (unknown skill references filtered)</li>
 *   <li>No unknown skill references survive validation</li>
 *   <li>Speech is non-empty for action plans</li>
 *   <li>Conversation responses have empty steps</li>
 * </ul>
 */
public class SmokeGateTest {

    // ═══════════════════════════════════════════════════════════════════════════
    // CORE SCENARIO FIXTURES (8 scenarios)
    // ═══════════════════════════════════════════════════════════════════════════

    /** Scenario 1: Simple mining command */
    static final String SCENARIO_MINE =
        "{\"steps\":[{\"skill\":\"mine_block\",\"args\":{\"block\":\"oak_log\",\"count\":8}}],\"speech\":\"참나무를 캐볼게요!\"}";

    /** Scenario 2: Crafting command */
    static final String SCENARIO_CRAFT =
        "{\"steps\":[{\"skill\":\"craft\",\"args\":{\"item\":\"wooden_pickaxe\",\"count\":1}}],\"speech\":\"나무 곡괭이를 만들게요.\"}";

    /** Scenario 3: Compound command (mine + craft) */
    static final String SCENARIO_COMPOUND =
        "{\"steps\":[{\"skill\":\"mine_block\",\"args\":{\"block\":\"oak_log\",\"count\":4}},{\"skill\":\"craft\",\"args\":{\"item\":\"wooden_pickaxe\",\"count\":1}}],\"speech\":\"나무 캐서 곡괭이 만들게!\"}";

    /** Scenario 4: Combat command */
    static final String SCENARIO_COMBAT =
        "{\"steps\":[{\"skill\":\"attack\",\"args\":{\"target\":\"zombie\"}}],\"speech\":\"좀비를 공격할게요!\"}";

    /** Scenario 5: Conversation (question) */
    static final String SCENARIO_CHAT =
        "{\"steps\":[],\"speech\":\"오늘은 좋은 날이야! 맑고 따뜻해.\"}";

    /** Scenario 6: Inventory query (conversation with specific info) */
    static final String SCENARIO_INVENTORY_QUERY =
        "{\"steps\":[],\"speech\":\"참나무 원목 12개, 조약돌 34개, 철 주괴 5개 있어!\"}";

    /** Scenario 7: Scan area (information request) */
    static final String SCENARIO_SCAN =
        "{\"steps\":[{\"skill\":\"scan_area\",\"args\":{\"radius\":16}}],\"speech\":\"주변을 살펴볼게요.\"}";

    /** Scenario 8: Multi-step farming */
    static final String SCENARIO_FARM =
        "{\"steps\":[{\"skill\":\"harvest_crops\",\"args\":{\"crop\":\"wheat\"}},{\"skill\":\"plant_seed\",\"args\":{\"seed\":\"wheat_seeds\"}}],\"speech\":\"밀 수확하고 다시 심을게요.\"}";

    private static final List<String> ALL_SCENARIOS = List.of(
        SCENARIO_MINE, SCENARIO_CRAFT, SCENARIO_COMPOUND, SCENARIO_COMBAT,
        SCENARIO_CHAT, SCENARIO_INVENTORY_QUERY, SCENARIO_SCAN, SCENARIO_FARM
    );

    private static final List<String> ACTION_SCENARIOS = List.of(
        SCENARIO_MINE, SCENARIO_CRAFT, SCENARIO_COMPOUND, SCENARIO_COMBAT,
        SCENARIO_SCAN, SCENARIO_FARM
    );

    private static final List<String> CONVERSATION_SCENARIOS = List.of(
        SCENARIO_CHAT, SCENARIO_INVENTORY_QUERY
    );

    // ── Valid skill set ─────────────────────────────────────────────────────

    private static final List<String> VALID_SKILLS = List.of(
        "mine_block", "dig_area", "scan_area", "eat", "craft",
        "goto", "follow", "stay", "defend", "flee", "explore",
        "build_structure", "place_block", "light_area", "cook",
        "smelt", "enchant", "brew", "repair", "fish",
        "harvest_crops", "plant_seed", "breed", "tame", "shear",
        "milk", "feed", "collect_eggs", "ride", "use_portal",
        "sleep", "emote", "give_item", "drop_item", "accept_item",
        "return_item", "take", "store", "sort_inventory",
        "pickup_items", "equip_best_weapon", "find_villager",
        "trade", "guard_area", "patrol", "build_bridge",
        "till_soil", "harvest_honey", "attack", "retreat"
    );

    private static TaskPlanner planner;
    private static RuntimeBlackboard blackboard;

    @BeforeAll
    static void setUp() {
        blackboard = new RuntimeBlackboard();

        SkillRegistry stubRegistry = new SkillRegistry() {
            @Override public Skill create(String skillName, JsonObject args) { return null; }
            @Override public SkillDescriptor descriptor(String skillName) {
                return VALID_SKILLS.contains(skillName)
                    ? new SkillDescriptor(skillName, true, false, false, List.of(), List.of())
                    : null;
            }
            @Override public List<PromptSkillDescriptor> promptCatalog() {
                return VALID_SKILLS.stream()
                    .map(n -> new PromptSkillDescriptor(n, List.of(), false))
                    .toList();
            }
            @Override public List<String> promptVisibleSkillNames() { return VALID_SKILLS; }
            @Override public List<RouteDescriptor> fastPathRoutes() { return List.of(); }
            @Override public List<String> allSkillNames() { return VALID_SKILLS; }
        };

        planner = new TaskPlanner(stubRegistry, blackboard, new ReplanPolicy());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // TESTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void replayCoreScenariosPass() {
        List<String> failures = new ArrayList<>();

        for (int i = 0; i < ALL_SCENARIOS.size(); i++) {
            String scenario = ALL_SCENARIOS.get(i);
            String label = "scenario[" + i + "]";

            try {
                TaskPlanner.Plan plan = parsePlan(scenario);
                if (plan == null) {
                    failures.add(label + ": parsed to null");
                    continue;
                }

                // Verify no unknown skill references survived
                for (TaskPlanner.SkillSpec step : plan.steps()) {
                    if (!VALID_SKILLS.contains(step.skillName())) {
                        failures.add(label + ": unknown skill survived: " + step.skillName());
                    }
                }

                // Verify speech is non-empty for action plans
                if (!plan.steps().isEmpty()) {
                    if (plan.speech() == null || plan.speech().isBlank()) {
                        failures.add(label + ": action plan has no speech");
                    }
                }

                // Verify PlannerFacade classification
                PlannerFacade.PlanResult result = PlannerFacade.classify(plan);
                if (plan.steps().isEmpty()) {
                    assertInstanceOf(PlannerFacade.PlanResult.SpeechOnly.class, result,
                        label + ": empty steps should classify as SpeechOnly");
                } else {
                    assertInstanceOf(PlannerFacade.PlanResult.ActionPlan.class, result,
                        label + ": non-empty steps should classify as ActionPlan");
                }

            } catch (Exception e) {
                failures.add(label + ": exception: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }

        assertTrue(failures.isEmpty(),
            "Replay failures:\n  " + String.join("\n  ", failures));
    }

    @Test
    void conversationResponsesHaveEmptySteps() {
        for (int i = 0; i < CONVERSATION_SCENARIOS.size(); i++) {
            String scenario = CONVERSATION_SCENARIOS.get(i);
            TaskPlanner.Plan plan = parsePlan(scenario);
            assertNotNull(plan, "conversation[" + i + "] should not be null");
            assertTrue(plan.steps().isEmpty(),
                "conversation[" + i + "] should have empty steps, got " + plan.steps().size());
            assertNotNull(plan.speech(), "conversation[" + i + "] should have speech");
            assertFalse(plan.speech().isBlank(), "conversation[" + i + "] speech should not be blank");
        }
    }

    @Test
    void actionPlansHaveSpeech() {
        for (int i = 0; i < ACTION_SCENARIOS.size(); i++) {
            String scenario = ACTION_SCENARIOS.get(i);
            TaskPlanner.Plan plan = parsePlan(scenario);
            assertNotNull(plan, "action[" + i + "] should not be null");
            assertFalse(plan.steps().isEmpty(),
                "action[" + i + "] should have steps");
            assertNotNull(plan.speech(), "action[" + i + "] should have speech");
            assertFalse(plan.speech().isBlank(), "action[" + i + "] speech should not be blank");
        }
    }

    @Test
    void noTruthViolationsInFixtures() {
        // Verify structural invariants across all fixtures:
        // 1. Every skill reference in a plan must be a known skill
        // 2. Plan IDs are monotonically increasing
        // 3. verifyPlan returns null (valid) for all parsed plans

        long lastPlanId = -1;
        List<String> violations = new ArrayList<>();

        for (int i = 0; i < ALL_SCENARIOS.size(); i++) {
            String scenario = ALL_SCENARIOS.get(i);
            TaskPlanner.Plan plan = parsePlan(scenario);
            if (plan == null) {
                violations.add("scenario[" + i + "]: null plan");
                continue;
            }

            // Plan ID monotonically increasing
            if (plan.planId() <= lastPlanId) {
                violations.add("scenario[" + i + "]: planId " + plan.planId()
                    + " not > previous " + lastPlanId);
            }
            lastPlanId = plan.planId();

            // All skill references valid
            for (TaskPlanner.SkillSpec step : plan.steps()) {
                if (!VALID_SKILLS.contains(step.skillName())) {
                    violations.add("scenario[" + i + "]: invalid skill " + step.skillName());
                }
            }

            // verifyPlan passes
            String error = planner.verifyPlan(plan);
            if (error != null) {
                violations.add("scenario[" + i + "]: verifyPlan failed: " + error);
            }

            // Steps count is within bounds (max 3 per prompt rule, but fixture may have more)
            if (plan.steps().size() > 5) {
                violations.add("scenario[" + i + "]: excessive steps: " + plan.steps().size());
            }
        }

        assertTrue(violations.isEmpty(),
            "Truth violations:\n  " + String.join("\n  ", violations));
    }

    @Test
    void codeFenceWrappedJsonStillParses() {
        String wrapped = "```json\n" + SCENARIO_MINE + "\n```";
        TaskPlanner.Plan plan = parsePlan(wrapped);
        assertNotNull(plan, "code-fence wrapped JSON should parse");
        assertEquals(1, plan.steps().size());
        assertEquals("mine_block", plan.steps().get(0).skillName());
    }

    @Test
    void legacySingleSkillFormatStillParses() {
        String legacy = "{\"skill\":\"eat\",\"args\":{\"item\":\"cooked_beef\"},\"speech\":\"먹을게요.\"}";
        TaskPlanner.Plan plan = parsePlan(legacy);
        assertNotNull(plan, "legacy format should parse");
        assertEquals(1, plan.steps().size());
        assertEquals("eat", plan.steps().get(0).skillName());
    }

    @Test
    void planSpeechExtractionWorks() {
        // Action plan speech
        TaskPlanner.Plan actionPlan = parsePlan(SCENARIO_MINE);
        String speech = planner.planSpeech(actionPlan);
        assertNotNull(speech);
        assertFalse(speech.isBlank());

        // Conversation speech
        TaskPlanner.Plan chatPlan = parsePlan(SCENARIO_CHAT);
        String chatSpeech = planner.planSpeech(chatPlan);
        assertNotNull(chatSpeech);
        assertFalse(chatSpeech.isBlank());

        // Null plan
        assertNull(planner.planSpeech(null));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Helpers
    // ═══════════════════════════════════════════════════════════════════════════

    private TaskPlanner.Plan parsePlan(String fixtureJson) {
        TaskPlanner.PlanToken token = new TaskPlanner.PlanToken(
            blackboard.nextCommandSeq(), UUID.randomUUID(), SkillSource.PLAYER_PLAN);
        return planner.parseAndValidate(fixtureJson, token, false);
    }
}
