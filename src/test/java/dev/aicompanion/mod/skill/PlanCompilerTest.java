package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure-logic tests for PlanCompiler.
 * Uses a stub SkillRegistry — no Minecraft bootstrap required.
 */
final class PlanCompilerTest {

    private static final List<String> KNOWN_SKILLS = List.of("goto", "follow", "craft", "mine_block");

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

    // ── compileSingle ────────────────────────────────────────────────────

    @Test
    void compileSingleWithKnownSkillReturnsNonEmptyPlan() {
        PlanCompiler.CompiledPlan plan = compiler.compileSingle("goto", "100 64 200", SkillSource.PLAYER_FAST_PATH);

        assertFalse(plan.isEmpty());
        assertEquals(1, plan.stepCount());
        assertEquals("goto", plan.steps().get(0).skillName());
        assertEquals("100 64 200", plan.steps().get(0).args());
        assertEquals(SkillSource.PLAYER_FAST_PATH, plan.source());
    }

    @Test
    void compileSingleWithUnknownSkillReturnsEmptyPlan() {
        PlanCompiler.CompiledPlan plan = compiler.compileSingle("fly_to_moon", "args", SkillSource.PLAYER_FAST_PATH);

        assertTrue(plan.isEmpty());
        assertEquals(0, plan.stepCount());
    }

    // ── compileFromPlanner ───────────────────────────────────────────────

    @Test
    void compileFromPlannerWithValidStepsReturnsValidatedPlan() {
        List<PlanCompiler.PlanStep> steps = List.of(
                new PlanCompiler.PlanStep("goto", "10 64 10", null, null),
                new PlanCompiler.PlanStep("mine_block", "stone", null, null)
        );

        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(steps, SkillSource.PLAYER_PLAN, "Let's go mining");

        assertFalse(plan.isEmpty());
        assertEquals(2, plan.stepCount());
        assertEquals("Let's go mining", plan.speech());
    }

    @Test
    void compileFromPlannerRemovesUnknownSkills() {
        List<PlanCompiler.PlanStep> steps = List.of(
                new PlanCompiler.PlanStep("goto", "10 64 10", null, null),
                new PlanCompiler.PlanStep("teleport", "anywhere", null, null),
                new PlanCompiler.PlanStep("craft", "wooden_pickaxe", null, null)
        );

        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(steps, SkillSource.PLAYER_PLAN, null);

        assertEquals(2, plan.stepCount());
        assertEquals("goto", plan.steps().get(0).skillName());
        assertEquals("craft", plan.steps().get(1).skillName());
    }

    @Test
    void compileFromPlannerWithAllUnknownReturnsEmptyPlan() {
        List<PlanCompiler.PlanStep> steps = List.of(
                new PlanCompiler.PlanStep("teleport", "a", null, null),
                new PlanCompiler.PlanStep("fly", "b", null, null)
        );

        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(steps, SkillSource.PLAYER_PLAN, null);

        assertTrue(plan.isEmpty());
    }

    @Test
    void compileFromPlannerWithNullStepsReturnsEmpty() {
        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(null, SkillSource.PLAYER_PLAN, null);
        assertTrue(plan.isEmpty());
    }

    @Test
    void compileFromPlannerWithEmptyListReturnsEmpty() {
        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(Collections.emptyList(), SkillSource.PLAYER_PLAN, null);
        assertTrue(plan.isEmpty());
    }

    // ── CompiledPlan helpers ─────────────────────────────────────────────

    @Test
    void compiledPlanIsEmptyWorksCorrectly() {
        assertTrue(PlanCompiler.CompiledPlan.EMPTY.isEmpty());

        PlanCompiler.CompiledPlan nonEmpty = compiler.compileSingle("goto", "0 0 0", SkillSource.PLAYER_FAST_PATH);
        assertFalse(nonEmpty.isEmpty());
    }

    @Test
    void compiledPlanStepCountWorksCorrectly() {
        assertEquals(0, PlanCompiler.CompiledPlan.EMPTY.stepCount());

        List<PlanCompiler.PlanStep> steps = List.of(
                new PlanCompiler.PlanStep("goto", "a", null, null),
                new PlanCompiler.PlanStep("follow", "b", null, null),
                new PlanCompiler.PlanStep("craft", "c", null, null)
        );
        PlanCompiler.CompiledPlan plan = compiler.compileFromPlanner(steps, SkillSource.PLAYER_PLAN, null);
        assertEquals(3, plan.stepCount());
    }
}
