package dev.aicompanion.mod.task.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import dev.aicompanion.mod.task.skill.SkillExecutionResult;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class SelfVerificationEngineTest {
    @Test
    void compareSnapshotsTracksInventoryDistanceAndBlockDiff() {
        SelfVerificationEngine engine = new SelfVerificationEngine();
        EnvironmentSnapshot before = new EnvironmentSnapshot(
            new BlockPos(0, 64, 0),
            Map.of("minecraft:iron_ore", 1),
            20.0D,
            20.0D,
            10L,
            false,
            List.of("zombie"),
            List.of("stone")
        );
        EnvironmentSnapshot after = new EnvironmentSnapshot(
            new BlockPos(3, 64, 4),
            Map.of("minecraft:iron_ore", 3, "minecraft:torch", 1),
            18.0D,
            19.0D,
            20L,
            false,
            List.of("zombie", "bat"),
            List.of("stone", "torch")
        );

        SelfVerificationEngine.SnapshotDiff diff = engine.compareSnapshots(before, after);
        assertEquals(2, diff.inventoryDelta().get("minecraft:iron_ore"));
        assertEquals(5.0D, diff.distanceMoved(), 0.0001D);
        assertTrue(diff.addedEntities().contains("bat"));
        assertTrue(diff.addedBlocks().contains("torch"));
    }

    @Test
    void judgeReturnsPassWhenSignalsAgree() {
        SelfVerificationEngine engine = new SelfVerificationEngine();
        SelfVerificationEngine.EnvironmentFeedback feedback = new SelfVerificationEngine.EnvironmentFeedback(
            1.0D,
            0.8D,
            0.7D,
            0.9D,
            SelfVerificationEngine.SnapshotDiff.empty()
        );
        VerificationResult result = engine.judge(
            feedback,
            SelfVerificationEngine.ErrorAnalysis.none(),
            new SelfVerificationEngine.LlmEvaluation(true, 0.8D, true, "verification:llm:lean_pass")
        );

        assertEquals(VerificationResult.VerificationStatus.PASS, result.status());
        assertTrue(result.confidence() >= 0.6D);
    }

    @Test
    void requestCodeFixAddsRecoveryForMissingTool() {
        SelfVerificationEngine engine = new SelfVerificationEngine();
        SkillRecord skill = new SkillRecord(
            "mine_iron",
            "mine iron",
            "status:skill.execute:mining:start\nreturn:skill.execute:mining:done",
            Map.of(),
            0.4D,
            1,
            1L,
            1L,
            SkillRegistry.SkillCategory.MINING,
            Set.of("generated"),
            List.of()
        );
        VerificationResult failed = new VerificationResult(
            VerificationResult.VerificationStatus.FAIL,
            0.2D,
            "verification:fail",
            SelfVerificationEngine.EnvironmentFeedback.empty(),
            new SelfVerificationEngine.ErrorAnalysis(SelfVerificationEngine.ErrorCategory.RESOURCE_MISSING, "missing tool", false),
            SelfVerificationEngine.LlmEvaluation.none()
        );

        String fixed = engine.requestCodeFix(skill, failed);
        assertTrue(fixed.contains("require:item=stone_pickaxe"));
        assertTrue(fixed.contains("return:skill.execute:recovered"));
    }

    @Test
    void partialSuccessUsesGoalCategoryHeuristic() {
        SelfVerificationEngine engine = new SelfVerificationEngine();
        CurriculumGoal goal = new CurriculumGoal("mine iron", SkillRegistry.SkillCategory.MINING, 2, List.of(), List.of(), CurriculumGoal.GoalStatus.IN_PROGRESS);
        SelfVerificationEngine.SnapshotDiff diff = new SelfVerificationEngine.SnapshotDiff(
            Map.of("minecraft:iron_ore", 1),
            4.0D,
            0,
            -1.0D,
            -1.0D,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            Map.of(),
            "verification:diff"
        );

        assertTrue(engine.evaluatePartialSuccess(diff, goal) >= SelfVerificationEngine.PARTIAL_SUCCESS_THRESHOLD);
    }
}
