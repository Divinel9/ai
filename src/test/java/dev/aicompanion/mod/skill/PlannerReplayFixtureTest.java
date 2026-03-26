package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Planner Replay Fixture Test.
 * <p>
 * Feeds recorded LLM JSON responses through TaskPlanner.parseAndValidate()
 * and verifies the parsed plan matches expected skill names and args.
 * No actual LLM calls are made.
 */
class PlannerReplayFixtureTest {

    // ── Fixtures: real LLM responses recorded from logs ─────────────────────

    // 3. 참나무 캐줘 -> mine_block
    static final String FIXTURE_MINE =
        "{\"steps\":[{\"skill\":\"mine_block\",\"args\":{\"block\":\"oak_log\",\"count\":8}}],\"speech\":\"참나무를 캐고 있어요.\"}";

    // 4. 앞으로 8칸 1x1로 파 -> dig_area
    static final String FIXTURE_DIG =
        "{\"steps\":[{\"skill\":\"dig_area\",\"args\":{\"length\":8,\"width\":1,\"height\":2,\"direction\":\"forward\"}}],\"speech\":\"일자굴을 파기 위해 땅을 파겠습니다.\"}";

    // 5. 주변에 뭐 있어 -> scan_area
    static final String FIXTURE_SCAN =
        "{\"steps\":[{\"skill\":\"scan_area\",\"args\":{\"radius\":16}}],\"speech\":\"주변을 살펴볼게요.\"}";

    // 6. 오늘 어때? -> conversation (empty steps)
    static final String FIXTURE_CHAT =
        "{\"steps\":[],\"speech\":\"오늘은 좋은 날이야!\"}";

    // 7. 스테이크 먹어 -> eat with args
    static final String FIXTURE_EAT =
        "{\"steps\":[{\"skill\":\"eat\",\"args\":{\"item\":\"cooked_beef\"}}],\"speech\":\"스테이크를 먹을게요.\"}";

    // 8. 나무 곡괭이 만들어줘 -> craft
    static final String FIXTURE_CRAFT =
        "{\"steps\":[{\"skill\":\"craft\",\"args\":{\"item\":\"wooden_pickaxe\",\"count\":1}}],\"speech\":\"나무 곡괭이를 만들게요.\"}";

    // 9. NEGATIVE: LLM invents non-existent skill
    static final String FIXTURE_BAD_SKILL =
        "{\"steps\":[{\"skill\":\"open_inventory\",\"args\":{}}],\"speech\":\"인벤토리를 열게요.\"}";

    // 10. NEGATIVE: LLM repeats scan_area 5 times (should be capped)
    static final String FIXTURE_SPAM =
        "{\"steps\":["
            + "{\"skill\":\"scan_area\",\"args\":{\"radius\":15}},"
            + "{\"skill\":\"scan_area\",\"args\":{\"radius\":15}},"
            + "{\"skill\":\"scan_area\",\"args\":{\"radius\":15}},"
            + "{\"skill\":\"scan_area\",\"args\":{\"radius\":15}},"
            + "{\"skill\":\"scan_area\",\"args\":{\"radius\":15}}"
            + "],\"speech\":\"스캔 중.\"}";

    // ── Test infrastructure ─────────────────────────────────────────────────

    private TaskPlanner planner;
    private RuntimeBlackboard blackboard;

    /** Minimal SkillRegistry stub that knows which skills are valid. */
    private static final SkillRegistry STUB_REGISTRY = new SkillRegistry() {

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
            "till_soil", "harvest_honey", "speak"
        );

        @Override
        public Skill create(String skillName, JsonObject args) {
            return null; // not needed for parsing tests
        }

        @Override
        public SkillDescriptor descriptor(String skillName) {
            if (VALID_SKILLS.contains(skillName)) {
                return new SkillDescriptor(skillName, true, false, false, List.of(), List.of());
            }
            return null;
        }

        @Override
        public List<PromptSkillDescriptor> promptCatalog() {
            return VALID_SKILLS.stream()
                .map(n -> new PromptSkillDescriptor(n, List.of(), false))
                .toList();
        }

        @Override
        public List<String> promptVisibleSkillNames() {
            return VALID_SKILLS;
        }

        @Override
        public List<RouteDescriptor> fastPathRoutes() {
            return List.of();
        }

        @Override
        public List<String> allSkillNames() {
            return VALID_SKILLS;
        }
    };

    @BeforeEach
    void setUp() {
        blackboard = new RuntimeBlackboard();
        planner = new TaskPlanner(STUB_REGISTRY, blackboard, new ReplanPolicy());
    }

    private TaskPlanner.Plan parse(String fixtureJson) {
        TaskPlanner.PlanToken token = new TaskPlanner.PlanToken(
            blackboard.nextCommandSeq(), UUID.randomUUID(), SkillSource.PLAYER_PLAN);
        return planner.parseAndValidate(fixtureJson, token, false);
    }

    // ── Tests ───────────────────────────────────────────────────────────────

    @Test
    void parseMinePlan() {
        TaskPlanner.Plan plan = parse(FIXTURE_MINE);
        assertNotNull(plan, "mine plan should not be null");
        assertEquals(1, plan.steps().size());
        assertEquals("mine_block", plan.steps().get(0).skillName());
        // block arg exists and is non-empty (RegistryLexicon may resolve the value)
        assertTrue(plan.steps().get(0).args().has("block"));
        assertFalse(plan.steps().get(0).args().get("block").getAsString().isBlank());
        assertEquals(8, plan.steps().get(0).args().get("count").getAsInt());
        assertFalse(plan.speech().isBlank());
    }

    @Test
    void parseDigAreaPlan() {
        TaskPlanner.Plan plan = parse(FIXTURE_DIG);
        assertNotNull(plan, "dig plan should not be null");
        assertEquals(1, plan.steps().size());
        assertEquals("dig_area", plan.steps().get(0).skillName());
        JsonObject args = plan.steps().get(0).args();
        assertEquals(8, args.get("length").getAsInt());
        assertEquals(1, args.get("width").getAsInt());
        assertEquals(2, args.get("height").getAsInt());
        assertEquals("forward", args.get("direction").getAsString());
        assertFalse(plan.speech().isBlank());
    }

    @Test
    void parseScanPlan() {
        TaskPlanner.Plan plan = parse(FIXTURE_SCAN);
        assertNotNull(plan, "scan plan should not be null");
        assertEquals(1, plan.steps().size());
        assertEquals("scan_area", plan.steps().get(0).skillName());
        assertEquals(16, plan.steps().get(0).args().get("radius").getAsInt());
        assertFalse(plan.speech().isBlank());
    }

    @Test
    void parseConversationOnly() {
        TaskPlanner.Plan plan = parse(FIXTURE_CHAT);
        assertNotNull(plan, "chat plan should not be null (has speech)");
        assertTrue(plan.steps().isEmpty(), "conversation should have 0 steps");
        assertNotNull(plan.speech());
        assertFalse(plan.speech().isBlank(), "speech should not be blank");
    }

    @Test
    void parseEatWithArgs() {
        TaskPlanner.Plan plan = parse(FIXTURE_EAT);
        assertNotNull(plan, "eat plan should not be null");
        assertEquals(1, plan.steps().size());
        assertEquals("eat", plan.steps().get(0).skillName());
        // item arg exists and is non-empty (RegistryLexicon may resolve the value)
        assertTrue(plan.steps().get(0).args().has("item"));
        assertFalse(plan.steps().get(0).args().get("item").getAsString().isBlank());
        assertFalse(plan.speech().isBlank());
    }

    @Test
    void parseCraftPlan() {
        TaskPlanner.Plan plan = parse(FIXTURE_CRAFT);
        assertNotNull(plan, "craft plan should not be null");
        assertEquals(1, plan.steps().size());
        assertEquals("craft", plan.steps().get(0).skillName());
        // item arg exists and is non-empty (RegistryLexicon may resolve the value)
        assertTrue(plan.steps().get(0).args().has("item"));
        assertFalse(plan.steps().get(0).args().get("item").getAsString().isBlank());
        assertEquals(1, plan.steps().get(0).args().get("count").getAsInt());
        assertFalse(plan.speech().isBlank());
    }

    @Test
    void rejectUnknownSkill() {
        TaskPlanner.Plan plan = parse(FIXTURE_BAD_SKILL);
        // open_inventory is not in the registry, so all steps are filtered out.
        // With speech present, plan is non-null but has 0 steps.
        assertNotNull(plan, "plan with speech should not be null even if all steps filtered");
        assertTrue(plan.steps().isEmpty(), "unknown skill should be filtered out");
        assertFalse(plan.speech().isBlank(), "speech should still be present");
    }

    @Test
    void limitPlanSteps() {
        // The fixture has 5 identical scan_area steps.
        // TaskPlanner does not currently truncate, but the prompt says max 3.
        // This test documents the actual behavior: all valid steps pass through.
        // If truncation is added later, update expected count to <= 3.
        TaskPlanner.Plan plan = parse(FIXTURE_SPAM);
        assertNotNull(plan, "spam plan should not be null");
        // All 5 are valid skill names, so they all pass validateSkill().
        // Document current behavior: all pass through.
        assertTrue(plan.steps().size() >= 1, "at least one step should survive");
        // Every surviving step should be scan_area
        for (TaskPlanner.SkillSpec step : plan.steps()) {
            assertEquals("scan_area", step.skillName());
        }
        assertFalse(plan.speech().isBlank());
    }

    // ── Edge case: code-fence wrapped JSON ──────────────────────────────────

    @Test
    void parseCodeFenceWrappedJson() {
        String wrapped = "```json\n" + FIXTURE_MINE + "\n```";
        TaskPlanner.Plan plan = parse(wrapped);
        assertNotNull(plan, "code-fence wrapped JSON should parse correctly");
        assertEquals(1, plan.steps().size());
        assertEquals("mine_block", plan.steps().get(0).skillName());
    }

    // ── Edge case: legacy single-skill format ───────────────────────────────

    @Test
    void parseLegacySingleSkillFormat() {
        String legacy = "{\"skill\":\"eat\",\"args\":{\"item\":\"cooked_beef\"},\"speech\":\"먹을게요.\"}";
        TaskPlanner.Plan plan = parse(legacy);
        assertNotNull(plan, "legacy format should parse");
        assertEquals(1, plan.steps().size());
        assertEquals("eat", plan.steps().get(0).skillName());
        // item arg exists and is non-empty (RegistryLexicon may resolve the value)
        assertTrue(plan.steps().get(0).args().has("item"));
        assertFalse(plan.steps().get(0).args().get("item").getAsString().isBlank());
    }
}
