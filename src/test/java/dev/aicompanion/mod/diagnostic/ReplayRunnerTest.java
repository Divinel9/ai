package dev.aicompanion.mod.diagnostic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.diagnostic.SessionRecorder.ReplayEntry;
import dev.aicompanion.mod.skill.*;
import dev.aicompanion.mod.skill.TaskPlanner.Plan;
import dev.aicompanion.mod.skill.TaskPlanner.PlanToken;
import dev.aicompanion.mod.skill.TaskPlanner.SkillSpec;
import dev.aicompanion.mod.ai.RuntimeBlackboard;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Replays recorded session entries through the planner parsing logic
 * to verify plan parsing consistency without launching Minecraft.
 * <p>
 * Uses fixture entries with hardcoded planner responses to test
 * that parseAndValidate produces the expected skill lists.
 */
class ReplayRunnerTest {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private TaskPlanner taskPlanner;

    @BeforeEach
    void setUp() {
        SkillRegistry registry = new StubSkillRegistry();
        RuntimeBlackboard blackboard = new RuntimeBlackboard();
        ReplanPolicy replanPolicy = new ReplanPolicy();
        taskPlanner = new TaskPlanner(registry, blackboard, replanPolicy);
    }

    @Test
    void replaySessionVerifiesPlannerParsing() {
        List<ReplayEntry> fixtures = buildFixtures();

        for (ReplayEntry entry : fixtures) {
            if (entry.plannerRawResponse() == null || entry.plannerRawResponse().isEmpty()) {
                // Fast-path entries have no planner response to parse
                continue;
            }

            PlanToken token = new PlanToken(1L, UUID.randomUUID(), SkillSource.PLAYER_PLAN);
            Plan plan = taskPlanner.parseAndValidate(entry.plannerRawResponse(), token, false);

            assertNotNull(plan, "Plan should not be null for input: " + entry.inputText());

            List<String> parsedSkills = plan.steps().stream()
                .map(SkillSpec::skillName)
                .toList();

            assertEquals(entry.planSkills(), parsedSkills,
                "Parsed skills should match recorded skills for input: " + entry.inputText());
        }
    }

    @Test
    void fastPathEntriesHaveNoPlanner() {
        List<ReplayEntry> fixtures = buildFixtures();

        for (ReplayEntry entry : fixtures) {
            if ("FAST_PATH".equals(entry.routeResult())) {
                assertNull(entry.plannerRawResponse(),
                    "Fast-path entry should have null plannerRawResponse");
                assertFalse(entry.routeSkill().isEmpty(),
                    "Fast-path entry should have a routeSkill");
            }
        }
    }

    @Test
    void replayEntrySerializationRoundTrip() {
        ReplayEntry entry = new ReplayEntry(
            System.currentTimeMillis(),
            "follow me",
            "FAST_PATH",
            "goto",
            null,
            List.of(),
            "Following you!",
            "TEMPLATE",
            "DISPATCHED",
            "",
            "",
            "{}",
            "{}"
        );

        String json = GSON.toJson(entry);
        ReplayEntry deserialized = GSON.fromJson(json, ReplayEntry.class);

        assertEquals(entry.inputText(), deserialized.inputText());
        assertEquals(entry.routeResult(), deserialized.routeResult());
        assertEquals(entry.routeSkill(), deserialized.routeSkill());
        assertEquals(entry.speechEmitted(), deserialized.speechEmitted());
    }

    // ── Fixtures ───────────────────────────────────────────────────────────

    private List<ReplayEntry> buildFixtures() {
        return List.of(
            // Fast-path: follow
            new ReplayEntry(
                1000L, "follow me", "FAST_PATH", "goto",
                null, List.of(),
                "Following you!", "TEMPLATE",
                "DISPATCHED", "", "", "{}", "{}"
            ),

            // Planner: single skill (mine diamond)
            new ReplayEntry(
                2000L, "mine some diamond", "PLANNER", "",
                "{\"speech\":\"I'll mine diamond for you!\",\"steps\":[{\"skill\":\"mine_block\",\"args\":{\"block\":\"diamond_ore\"}}]}",
                List.of("mine_block"),
                "I'll mine diamond for you!", "LLM_PLAN",
                "DISPATCHED", "", "", "{}", "{}"
            ),

            // Planner: multi-step plan
            new ReplayEntry(
                3000L, "build a house", "PLANNER", "",
                "{\"speech\":\"Let me build that for you.\",\"steps\":[{\"skill\":\"mine_block\",\"args\":{\"block\":\"oak_log\",\"count\":20}},{\"skill\":\"craft\",\"args\":{\"item\":\"oak_planks\",\"count\":80}},{\"skill\":\"build_structure\",\"args\":{\"blueprint\":\"house\"}}]}",
                List.of("mine_block", "craft", "build_structure"),
                "Let me build that for you.", "LLM_PLAN",
                "DISPATCHED", "", "", "{}", "{}"
            ),

            // Planner: legacy single-skill format
            new ReplayEntry(
                4000L, "eat something", "PLANNER", "",
                "{\"speech\":\"Eating now.\",\"skill\":\"eat\",\"args\":{}}",
                List.of("eat"),
                "Eating now.", "LLM_PLAN",
                "DISPATCHED", "", "", "{}", "{}"
            ),

            // Reject: stop command
            new ReplayEntry(
                5000L, "stop", "REJECT", "",
                null, List.of(),
                "", "TEMPLATE",
                "DISPATCHED", "", "", "{}", "{}"
            )
        );
    }

    // ── Stub Registry ──────────────────────────────────────────────────────

    /**
     * Minimal SkillRegistry that accepts any known test skill name.
     */
    private static class StubSkillRegistry implements SkillRegistry {

        private static final List<String> KNOWN_SKILLS = List.of(
            "goto", "mine_block", "craft", "build_structure", "eat",
            "explore", "defend", "place_block", "store", "give_item"
        );

        @Override
        public Skill create(String skillName, JsonObject args) {
            return null; // Not needed for parse testing
        }

        @Override
        public SkillDescriptor descriptor(String skillName) {
            if (KNOWN_SKILLS.contains(skillName)) {
                return new SkillDescriptor(
                    skillName,
                    true,   // promptVisible
                    true,   // routerEligible
                    false,  // explicitRequestOnly
                    List.of(),  // aliases
                    List.of()   // exampleArgs
                );
            }
            return null;
        }

        @Override
        public List<PromptSkillDescriptor> promptCatalog() {
            return List.of();
        }

        @Override
        public List<String> promptVisibleSkillNames() {
            return KNOWN_SKILLS;
        }

        @Override
        public List<RouteDescriptor> fastPathRoutes() {
            return List.of();
        }

        @Override
        public List<String> allSkillNames() {
            return KNOWN_SKILLS;
        }
    }
}
