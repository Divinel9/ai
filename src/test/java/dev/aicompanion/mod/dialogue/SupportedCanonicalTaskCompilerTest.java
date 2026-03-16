package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.behavior.CompanionDirective;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class SupportedCanonicalTaskCompilerTest {
    private final SupportedCanonicalTaskCompiler compiler = new SupportedCanonicalTaskCompiler();

    @Test
    void compilesFollowTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("follow", 0.9D, "test")
            .withOmniMetadata("follow_positioning", "follow_player", new JsonObject(), false, null, List.of("FOLLOW_PLAYER"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.FOLLOW_PLAYER, task.kind());
        assertEquals(Optional.of(CompanionDirective.FOLLOW_PLAYER), task.directive());
    }

    @Test
    void compilesGuardTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("guard", 0.9D, "test")
            .withOmniMetadata("follow_positioning", "guard_area", new JsonObject(), false, null, List.of("GUARD_AREA"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.GUARD_AREA, task.kind());
        assertEquals(Optional.of(CompanionDirective.GUARD_AREA), task.directive());
    }

    @Test
    void compilesPatrolTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("patrol", 0.9D, "test")
            .withOmniMetadata("follow_positioning", "patrol_area", new JsonObject(), false, null, List.of("PATROL_AREA"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.PATROL_AREA, task.kind());
        assertEquals(Optional.of(CompanionDirective.PATROL_AREA), task.directive());
    }

    @Test
    void compilesLeadWayTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("lead", 0.9D, "test")
            .withOmniMetadata("follow_positioning", "lead_way", new JsonObject(), false, null, List.of("LEAD_WAY"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.LEAD_WAY, task.kind());
        assertEquals(Optional.of(CompanionDirective.EXPLORE_AREA), task.directive());
    }

    @Test
    void compilesCombatTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("fight", 0.9D, "test")
            .withOmniMetadata("protection_combat", "attack_target", new JsonObject(), false, null, List.of("COMBAT_SUPPORT"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.COMBAT_SUPPORT, task.kind());
        assertEquals(Optional.of(CompanionDirective.COMBAT_SUPPORT), task.directive());
    }

    @Test
    void compilesRecoveryTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("run away", 0.9D, "test")
            .withOmniMetadata("fluids_fire_hazards", "recover_to_safety", new JsonObject(), false, null, List.of("RECOVER_TO_SAFETY"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.RECOVER_TO_SAFETY, task.kind());
        assertEquals(Optional.of(CompanionDirective.SURVIVAL_RECOVER), task.directive());
    }

    @Test
    void compilesGatherTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("gather", 0.9D, "test")
            .withOmniMetadata("gathering_resources", "gather_resource", new JsonObject(), false, null, List.of("GATHER_RESOURCE"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.GATHER_RESOURCE, task.kind());
        assertEquals(Optional.of(CompanionDirective.GATHER_RESOURCE), task.directive());
    }

    @Test
    void compilesBuildTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("build", 0.9D, "test")
            .withOmniMetadata("building_placing", "build_structure", new JsonObject(), false, null, List.of("BUILD_STRUCTURE"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.BUILD_STRUCTURE, task.kind());
        assertEquals(Optional.of(CompanionDirective.BUILD_STRUCTURE), task.directive());
    }

    @Test
    void compilesReportTaskWithoutDirective() {
        DialogueIntent intent = DialogueIntent.freeform("inventory", 0.9D, "test")
            .withOmniMetadata("observation_reporting", "inventory_report", new JsonObject(), false, null, List.of("REPORT_INVENTORY"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.REPORT_INVENTORY, task.kind());
        assertTrue(task.directive().isEmpty());
    }

    @Test
    void compilesTaskQueueReportWithoutDirective() {
        DialogueIntent intent = DialogueIntent.freeform("queue", 0.9D, "test")
            .withOmniMetadata("system_voice_task_control", "show_task_queue", new JsonObject(), false, null, List.of("REPORT_TASK_QUEUE"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.REPORT_TASK_QUEUE, task.kind());
        assertTrue(task.directive().isEmpty());
    }

    @Test
    void compilesPauseAndResumeControlsWithoutDirective() {
        DialogueIntent pauseIntent = DialogueIntent.freeform("pause", 0.9D, "test")
            .withOmniMetadata("system_voice_task_control", "pause_resume", new JsonObject(), false, null, List.of("PAUSE_TASK"));
        DialogueIntent resumeIntent = DialogueIntent.freeform("resume", 0.9D, "test")
            .withOmniMetadata("system_voice_task_control", "pause_resume", new JsonObject(), false, null, List.of("RESUME_TASK"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask pauseTask = this.compiler.compile(pauseIntent).orElseThrow();
        SupportedCanonicalTaskCompiler.SupportedCanonicalTask resumeTask = this.compiler.compile(resumeIntent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.PAUSE_TASK, pauseTask.kind());
        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.RESUME_TASK, resumeTask.kind());
        assertTrue(pauseTask.directive().isEmpty());
        assertTrue(resumeTask.directive().isEmpty());
    }

    @Test
    void compilesDiagnosticsReportWithoutDirective() {
        DialogueIntent intent = DialogueIntent.freeform("diagnostics", 0.9D, "test")
            .withOmniMetadata("system_voice_task_control", "diagnostics", new JsonObject(), false, null, List.of("REPORT_DIAGNOSTICS"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.REPORT_DIAGNOSTICS, task.kind());
        assertTrue(task.directive().isEmpty());
    }

    @Test
    void compilesStandbyControlWithoutDirective() {
        DialogueIntent intent = DialogueIntent.freeform("standby", 0.9D, "test")
            .withOmniMetadata("system_voice_task_control", "despawn_or_standby", new JsonObject(), false, null, List.of("ENTER_STANDBY_MODE"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.ENTER_STANDBY_MODE, task.kind());
        assertTrue(task.directive().isEmpty());
    }

    @Test
    void fallsBackToPlanWhenCanonicalActionIsMissing() {
        DialogueIntent intent = DialogueIntent.freeform("wait", 0.9D, "test")
            .withPlan(List.of(new DialoguePlanStep(1, "WAIT", new JsonObject(), "Companion holds position.")));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.HOLD_POSITION, task.kind());
        assertEquals(Optional.of(CompanionDirective.WAIT), task.directive());
    }

    @Test
    void prefersSupportedCanonicalBuildActionBeforeLaterPlanSteps() {
        DialogueIntent intent = DialogueIntent.freeform("build then scout", 0.9D, "test")
            .withOmniMetadata("building_placing", "build_structure", new JsonObject(), false, null, List.of("BUILD_STRUCTURE"))
            .withPlan(List.of(
                new DialoguePlanStep(1, "BUILD_STRUCTURE", new JsonObject(), "Build nearby shelter."),
                new DialoguePlanStep(2, "EXPLORE_AREA", new JsonObject(), "Scout nearby area.")
            ));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.BUILD_STRUCTURE, task.kind());
        assertEquals(Optional.of(CompanionDirective.BUILD_STRUCTURE), task.directive());
    }

    @Test
    void compilesExploreTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("scout", 0.9D, "test")
            .withOmniMetadata("exploration_navigation", "scout_ahead", new JsonObject(), false, null, List.of("EXPLORE_AREA"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.EXPLORE_AREA, task.kind());
        assertEquals(Optional.of(CompanionDirective.EXPLORE_AREA), task.directive());
    }

    @Test
    void compilesDigTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("dig", 0.9D, "test")
            .withOmniMetadata("mining_digging", "flatten_area", new JsonObject(), false, null, List.of("DIG_TERRAIN"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.DIG_TERRAIN, task.kind());
        assertEquals(Optional.of(CompanionDirective.DIG_TERRAIN), task.directive());
    }

    @Test
    void compilesPrepareFarmlandTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("prepare farmland", 0.9D, "test")
            .withOmniMetadata("farming_crops", "prepare_farmland", new JsonObject(), false, null, List.of("PREPARE_FARMLAND"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.PREPARE_FARMLAND, task.kind());
        assertEquals(Optional.of(CompanionDirective.FARMING_ASSIST), task.directive());
    }

    @Test
    void compilesPlayJukeboxTaskFromCanonicalAction() {
        DialogueIntent intent = DialogueIntent.freeform("play jukebox", 0.9D, "test")
            .withOmniMetadata("redstone_utility", "jukebox", new JsonObject(), false, null, List.of("PLAY_JUKEBOX"));

        SupportedCanonicalTaskCompiler.SupportedCanonicalTask task = this.compiler.compile(intent).orElseThrow();

        assertEquals(SupportedCanonicalTaskCompiler.TaskKind.PLAY_JUKEBOX, task.kind());
        assertEquals(Optional.of(CompanionDirective.UTILITY_ASSIST), task.directive());
    }
}
