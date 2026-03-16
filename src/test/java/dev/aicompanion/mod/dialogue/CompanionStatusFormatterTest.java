package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class CompanionStatusFormatterTest {
    @Test
    void formatsPlannerStatusWithDecisionDangerFocusAndTrends() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.EXPLORE_AREA);
        settings.setLastAutonomousDecision("explore-cave");
        settings.setLastAutonomousDecisionScore(4.25D);
        settings.setLastAutonomousDecisionReason("target=cave, confidence=0.65, score=4.25");
        settings.setLastAutonomousDecisionComparison("picked explore-cave(4.25) over gather-wood(3.10)");
        settings.setLastAutonomousCandidateSummary("explore-cave=4.25 | gather-wood=3.10 | observe=2.00");
        settings.setLastDangerScore(1.5D);
        settings.setRequestedExplorationTarget("cave");

        MemorySystem memorySystem = new MemorySystem();
        memorySystem.rememberPointOfInterest("shelter", "oak shelter", new BlockPos(3, 64, 3), 10L);
        memorySystem.record(MemoryEventType.OBSERVATION, "Checked nearby merchant offers: farmer -> Bread, Pumpkin Pie", 3, 12L, new BlockPos(4, 64, 4));
        memorySystem.record(MemoryEventType.OBSERVATION, "Scouted nearby cave sector around 6,64,6 and found a usable lead", 2, 14L, new BlockPos(6, 64, 6));
        memorySystem.record(MemoryEventType.OBSERVATION, "Planner selected: gather-wood | resource=wood | picked gather-wood(4.10) over observe(2.00)", 2, 15L, new BlockPos(5, 64, 5));
        memorySystem.record(MemoryEventType.OBSERVATION, "Planner selected: explore-cave | target=cave | picked explore-cave(4.25) over gather-wood(3.10) | candidates=explore-cave=4.25 | gather-wood=3.10 | observe=2.00", 2, 16L, new BlockPos(6, 64, 6));
        memorySystem.record(MemoryEventType.ACTION_OUTCOME, "Nearby container could not accept carried resources", 4, 18L, new BlockPos(7, 64, 7));
        memorySystem.recordActionOutcome("explore_target_cave_found", true, 19L, new BlockPos(6, 64, 6), "found cave lead");
        memorySystem.recordActionOutcome("gather_wood", true, 20L, new BlockPos(8, 64, 8), "wood ok");
        memorySystem.recordActionOutcome("farm_harvest_wheat", true, 21L, new BlockPos(5, 64, 5), "wheat ok");

        CompanionPerceptionSnapshot snapshot = new CompanionPerceptionSnapshot(
            List.of(),
            List.of(),
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            "clear",
            false,
            20.0F,
            18,
            6.0D,
            true,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            BlockPos.ORIGIN
        );

        String reply = CompanionStatusFormatter.formatStatus(settings, snapshot, memorySystem);

        assertTrue(reply.contains("explore-cave"));
        assertTrue(reply.contains("1.5"));
        assertTrue(reply.contains("cave"));
        assertTrue(reply.contains("usable lead"));
    }

    @Test
    void formatsInventorySummaryWithoutGameItemBootstrap() {
        String reply = CompanionStatusFormatter.formatInventorySummary(
            "3xoak_log, 2xcoal",
            "empty-hand",
            "torch",
            List.of("leather cap")
        );

        assertTrue(reply.contains("3xoak_log"));
        assertTrue(reply.contains("torch"));
        assertTrue(reply.contains("leather cap"));
    }

    @Test
    void formatsDecisionHistoryTail() {
        String history = CompanionStatusFormatter.formatDecisionHistory(List.of(
            "100:observe:2.00",
            "220:explore-area:4.25",
            "340:gather-wood:5.00"
        ));

        assertEquals("observe(2.00) -> explore-area(4.25) -> gather-wood(5.00)", history);
    }

    @Test
    void formatsAutonomyFocusForGatherAndFarming() {
        CompanionBehaviorSettings gatherSettings = new CompanionBehaviorSettings();
        gatherSettings.setRequestedResource("wood");
        MemorySystem gatherMemory = new MemorySystem();
        gatherMemory.recordActionOutcome("gather_wood", true, 10L, BlockPos.ORIGIN, "ok");

        String gatherFocus = CompanionStatusFormatter.formatAutonomyFocus(gatherSettings, gatherMemory);

        assertTrue(gatherFocus.contains("wood"));

        CompanionBehaviorSettings farmSettings = new CompanionBehaviorSettings();
        farmSettings.setRequestedFarmingTarget("wheat");
        MemorySystem farmMemory = new MemorySystem();
        farmMemory.recordActionOutcome("farm_harvest_wheat", true, 10L, BlockPos.ORIGIN, "ok");
        farmMemory.recordActionOutcome("farm_plant_wheat", false, 20L, BlockPos.ORIGIN, "fail");

        String farmFocus = CompanionStatusFormatter.formatAutonomyFocus(farmSettings, farmMemory);

        assertTrue(farmFocus.contains("wheat"));
    }

    @Test
    void formatsGuardAreaObjective() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.GUARD_AREA);
        settings.setRequestedGuardRadius(6.0D);

        String reply = CompanionStatusFormatter.formatStatus(settings, CompanionPerceptionSnapshot.empty(), new MemorySystem());

        assertTrue(reply.contains("6\ube14\ub85d"));
        assertTrue(reply.contains("\uc9c0\ud0a4"));
    }

    @Test
    void formatsPatrolAreaObjective() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.PATROL_AREA);
        settings.setRequestedGuardRadius(6.0D);

        String reply = CompanionStatusFormatter.formatStatus(settings, CompanionPerceptionSnapshot.empty(), new MemorySystem());

        assertTrue(reply.contains("6블록"));
        assertTrue(reply.contains("순찰"));
    }

    @Test
    void formatsLeadWayObjective() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.EXPLORE_AREA);
        settings.setRequestedLeadMode(true);
        settings.setRequestedExplorationTarget("village");

        String reply = CompanionStatusFormatter.formatStatus(settings, CompanionPerceptionSnapshot.empty(), new MemorySystem());

        assertTrue(reply.contains("village"));
        assertTrue(reply.contains("\uc548\ub0b4"));
    }

    @Test
    void formatsKeepDistanceObjective() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        settings.setRequestedFollowDistanceOverride(6.5D);

        String reply = CompanionStatusFormatter.formatStatus(settings, CompanionPerceptionSnapshot.empty(), new MemorySystem());

        assertTrue(reply.contains("7블록"));
        assertTrue(reply.contains("거리를 두고 따라가는"));
    }
}