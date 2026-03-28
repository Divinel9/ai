package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Edge-case tests for {@link PlanCompiler}.
 * Uses a stub SkillRegistry -- no Minecraft bootstrap required.
 */
final class PlanCompilerEdgeCaseTest {

    private static final List<String> KNOWN_SKILLS =
            List.of("goto", "follow", "craft", "mine_block", "place_block", "smelt", "store");

    private final SkillRegistry stubRegistry = new SkillRegistry() {
        @Override public Skill create(String skillName, JsonObject args) { return null; }
        @Override public SkillDescriptor descriptor(String skillName) { return null; }
        @Override public List<PromptSkillDescriptor> promptCatalog() { return List.of(); }
        @Override public List<String> promptVisibleSkillNames() { return KNOWN_SKILLS; }
        @Override public List<RouteDescriptor> fastPathRoutes() { return List.of(); }
        @Override public List<String> allSkillNames() { return KNOWN_SKILLS; }
    };

    private PlanCompiler compiler;

    @BeforeEach
    void setUp() {
        compiler = new PlanCompiler(stubRegistry);
    }

    // ── 100-step plan ────────────────────────────────────────────────────

    @Test
    void handles100StepPlan() {
        List<PlanCompiler.PlanStep> steps = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            String skill = KNOWN_SKILLS.get(i % KNOWN_SKILLS.size());
            steps.add(new PlanCompiler.PlanStep(skill, "arg_" + i, null, null));
        }

        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(
                steps, SkillSource.PLAYER_PLAN, "big plan");

        assertFalse(plan.isEmpty());
        assertEquals(100, plan.stepCount(), "All 100 steps should survive validation");
        assertEquals("big plan", plan.speech());
    }

    @Test
    void handles100StepPlanWithSomeUnknown() {
        List<PlanCompiler.PlanStep> steps = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            // Every 10th step is an unknown skill
            String skill = (i % 10 == 0) ? "unknown_" + i : KNOWN_SKILLS.get(i % KNOWN_SKILLS.size());
            steps.add(new PlanCompiler.PlanStep(skill, "arg_" + i, null, null));
        }

        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(
                steps, SkillSource.PLAYER_PLAN, null);

        // 10 unknown skills removed out of 100
        assertEquals(90, plan.stepCount());
        // Verify none of the unknown skills survived
        for (PlanCompiler.PlanStep step : plan.steps()) {
            assertFalse(step.skillName().startsWith("unknown_"),
                    "Unknown skill should have been filtered: " + step.skillName());
        }
    }

    // ── Repeated same skill ──────────────────────────────────────────────

    @Test
    void handlesRepeatedSameSkill() {
        List<PlanCompiler.PlanStep> steps = IntStream.range(0, 20)
                .mapToObj(i -> new PlanCompiler.PlanStep("mine_block", "stone_" + i, null, null))
                .toList();

        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(
                steps, SkillSource.PLAYER_PLAN, "mine all the stone");

        assertFalse(plan.isEmpty());
        assertEquals(20, plan.stepCount());
        // All steps should be mine_block
        for (PlanCompiler.PlanStep step : plan.steps()) {
            assertEquals("mine_block", step.skillName());
        }
    }

    @Test
    void compileSingleRepeatedCallsProduceIndependentPlans() {
        PlanCompiler.CompiledPlan plan1 = compiler.compileSingle("goto", "0 64 0", SkillSource.PLAYER_FAST_PATH);
        PlanCompiler.CompiledPlan plan2 = compiler.compileSingle("goto", "100 64 100", SkillSource.PLAYER_FAST_PATH);

        assertEquals(1, plan1.stepCount());
        assertEquals(1, plan2.stepCount());
        assertEquals("0 64 0", plan1.steps().get(0).args());
        assertEquals("100 64 100", plan2.steps().get(0).args());
    }

    // ── Special characters in args ───────────────────────────────────────

    @Test
    void argsWithUnicodeCharacters() {
        PlanCompiler.CompiledPlan plan = compiler.compileSingle(
                "goto", "100 64 200 # 한글 인자", SkillSource.PLAYER_FAST_PATH);

        assertFalse(plan.isEmpty());
        assertEquals("100 64 200 # 한글 인자", plan.steps().get(0).args());
    }

    @Test
    void argsWithSpecialSymbols() {
        String specialArgs = "target=\"player\" & action=<attack> | fallback='flee'";
        PlanCompiler.CompiledPlan plan = compiler.compileSingle(
                "follow", specialArgs, SkillSource.PLAYER_FAST_PATH);

        assertFalse(plan.isEmpty());
        assertEquals(specialArgs, plan.steps().get(0).args());
    }

    @Test
    void argsWithNewlinesAndTabs() {
        String multilineArgs = "line1\nline2\ttabbed";
        PlanCompiler.CompiledPlan plan = compiler.compileSingle(
                "craft", multilineArgs, SkillSource.PLAYER_FAST_PATH);

        assertFalse(plan.isEmpty());
        assertEquals(multilineArgs, plan.steps().get(0).args());
    }

    @Test
    void argsWithEmptyString() {
        PlanCompiler.CompiledPlan plan = compiler.compileSingle(
                "mine_block", "", SkillSource.PLAYER_FAST_PATH);

        assertFalse(plan.isEmpty());
        assertEquals("", plan.steps().get(0).args());
    }

    @Test
    void argsWithNullValue() {
        PlanCompiler.CompiledPlan plan = compiler.compileSingle(
                "goto", null, SkillSource.PLAYER_FAST_PATH);

        assertFalse(plan.isEmpty());
        assertNull(plan.steps().get(0).args());
    }

    @Test
    void planStepsWithSpecialCharsInFromPlanner() {
        List<PlanCompiler.PlanStep> steps = List.of(
                new PlanCompiler.PlanStep("goto", "{\"x\":10,\"y\":64,\"z\":20}", null, null),
                new PlanCompiler.PlanStep("craft", "item='wooden_pickaxe' && count=1", null, null),
                new PlanCompiler.PlanStep("mine_block", "block:<stone> @(0,60,0)", null, null)
        );

        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(
                steps, SkillSource.PLAYER_PLAN, null);

        assertEquals(3, plan.stepCount());
        assertEquals("{\"x\":10,\"y\":64,\"z\":20}", plan.steps().get(0).args());
        assertEquals("item='wooden_pickaxe' && count=1", plan.steps().get(1).args());
        assertEquals("block:<stone> @(0,60,0)", plan.steps().get(2).args());
    }
}
