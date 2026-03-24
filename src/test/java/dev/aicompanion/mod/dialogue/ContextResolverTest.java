package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.AutonomousActivityController;
import dev.aicompanion.mod.ai.CompanionBrain;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.observation.ObservationReportHandler;
import dev.aicompanion.mod.task.auto.AutoDailyRoutine;
import dev.aicompanion.mod.task.longterm.LongTermGoalManager;
import dev.aicompanion.mod.task.learning.LearningSystemManager;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class ContextResolverTest {
    @Test
    void resolvesHereToCompanionPosition() {
        BlockPos resolved = ContextResolver.resolveLocation("여기", new BlockPos(3, 64, 7), null, null, null);
        assertEquals(new BlockPos(3, 64, 7), resolved);
    }

    @Test
    void computesPlayerFrontOffsetFromFacing() {
        assertEquals(new BlockPos(10, 64, 9), ContextResolver.playerFrontForTest(new BlockPos(10, 64, 10), Direction.NORTH));
    }

    @Test
    void returnsNullWhenLookReferenceHasNoRaycastHit() {
        assertNull(ContextResolver.resolveLocation("저기", new BlockPos(0, 64, 0), null, null, null));
        assertNull(ContextResolver.resolveContainer("집 상자", null, null));
    }

    @Test
    void detectsLookDirectionKeywords() {
        assertTrue(ContextResolver.refersToLookDirection("저쪽으로 가"));
        assertFalse(ContextResolver.refersToLookDirection("여기로 와"));
    }

    @Test
    void resolvesRecentGenericLocationReferenceToMostRecentPosition() {
        ContextResolver resolver = new ContextResolver(new ArrayDeque<>(), new HashMap<>());
        resolver.rememberRecentPositionInternal("build", new BlockPos(1, 64, 1));
        resolver.rememberRecentPositionInternal("build", new BlockPos(8, 65, 8));

        assertEquals(
            new BlockPos(8, 65, 8),
            resolver.resolveRememberedReference("아까 그 위치로 가", null, null)
        );
    }

    @Test
    void resolvesRecentDigReferenceFromRememberedTaskLocation() {
        ContextResolver resolver = new ContextResolver(new ArrayDeque<>(), new HashMap<>());

        assertEquals(
            new BlockPos(3, 20, 3),
            resolver.resolveRememberedReference("아까 채굴하던 곳으로 가", null, new BlockPos(3, 20, 3))
        );
    }

    @Test
    void resolvesHomeReferenceFromRememberedPoi() {
        ContextResolver resolver = new ContextResolver(new ArrayDeque<>(), new HashMap<>());

        assertEquals(
            new BlockPos(12, 64, 12),
            resolver.resolveRememberedReference("집으로 가", new BlockPos(12, 64, 12), null)
        );
    }

    @Test
    void detectsRecentLocationKeywords() {
        assertTrue(ContextResolver.refersToRecentLocation("방금 전 거기로 가"));
        assertFalse(ContextResolver.refersToRecentLocation("저기로 가"));
    }

    @Test
    void testLocationInference() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.rememberPointOfInterest("home", "집", new BlockPos(12, 64, 12), 100L);

        ContextResolver resolver = new ContextResolver();
        assertEquals(new BlockPos(12, 64, 12), resolver.inferLocation("집으로 가", new BlockPos(0, 64, 0), memorySystem));
        assertEquals(new BlockPos(20, 64, 0), resolver.inferLocation("저기로 가", new BlockPos(0, 64, 0), memorySystem));
    }

    @Test
    void exposesRecentLearningContextFromSharedManager() {
        LearningSystemManager manager = new LearningSystemManager();
        manager.engine().recordDeathExperience("creeper_explosion", new BlockPos(4, 64, 4), "iron", "fight_creeper", 8, 18000L);
        manager.engine().recordExplorationExperience("north", true, new BlockPos(8, 70, 8), "north_path", 80L, 200L);
        manager.engine().tick(24000L);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getLearningSystemManager()).thenReturn(manager);

        List<String> context = new ContextResolver().recentLearningContext(companion, 6);
        assertTrue(context.stream().allMatch(code -> code.startsWith("learning:")));
        assertTrue(context.stream().anyMatch(code -> code.startsWith("learning:explore_direction=")));
    }

    @Test
    void exposesRecentAutonomyContextFromControllerState() {
        AutonomousActivityController controller = new AutonomousActivityController(null, null, null, null);
        NbtCompound root = new NbtCompound();
        NbtCompound state = new NbtCompound();
        state.putString("LastDecisionKey", "cook-food");
        state.putLong("LastDecisionTick", 120L);
        state.putLong("CurrentActivityStartedAt", 100L);
        state.putLong("LastOutcomeFeedbackTick", 140L);
        state.putString("CurrentActivityStatus", "autonomy:state:key=cook-food:action=smelt_items:score=3.20");
        NbtList history = new NbtList();
        history.add(NbtString.of("autonomy:state:key=store-items:action=store_items_in_container:score=2.10"));
        history.add(NbtString.of("autonomy:state:key=cook-food:action=smelt_items:score=3.20"));
        state.put("History", history);
        NbtList events = new NbtList();
        events.add(NbtString.of("autonomy:event:type=switch:key=cook-food"));
        state.put("Events", events);
        NbtList stats = new NbtList();
        NbtCompound stat = new NbtCompound();
        stat.putString("Key", "cook-food");
        stat.putInt("Starts", 3);
        stat.putInt("Successes", 2);
        stat.putInt("Failures", 1);
        stat.putInt("Stalls", 0);
        stat.putLong("LastStartedAt", 100L);
        stat.putLong("TotalDurationTicks", 240L);
        stats.add(stat);
        state.put("Stats", stats);
        state.put("Reserved", new NbtList());
        root.put("autonomous_state", state);
        controller.readNbt(root);

        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastAutonomousDecision("cook-food");
        CompanionBrain brain = Mockito.mock(CompanionBrain.class);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getCompanionBrain()).thenReturn(brain);
        Mockito.when(companion.getBehaviorSettings()).thenReturn(settings);
        Mockito.when(brain.getAutonomousActivityController()).thenReturn(controller);

        List<String> context = new ContextResolver().recentAutonomyContext(companion, 3);
        assertTrue(context.stream().anyMatch(code -> code.startsWith("autonomy:state:key=cook-food")));
        assertTrue(context.stream().anyMatch(code -> code.equals("autonomy:decision=cook-food")));
        assertTrue(context.stream().anyMatch(code -> code.equals("autonomy:event:type=switch:key=cook-food")));
        assertTrue(context.stream().anyMatch(code -> code.startsWith("autonomy:stats:key=cook-food:starts=3")));
    }

    @Test
    void exposesRecentObservationContextFromReportHistory() {
        ObservationReportHandler reportHandler = new ObservationReportHandler();
        NbtCompound root = new NbtCompound();
        NbtCompound state = new NbtCompound();
        state.putString("CachedAutonomousSummary", "observation:forecast:danger:radius=12:reason=night:severity=72");
        NbtCompound frequencyState = new NbtCompound();
        NbtList history = new NbtList();
        NbtCompound historyEntry = new NbtCompound();
        historyEntry.putLong("Tick", 220L);
        historyEntry.putString("ReportCode", "observation:forecast:danger:radius=12:reason=night:severity=72");
        historyEntry.putString("Type", "forecast");
        historyEntry.putString("Channel", "advise");
        historyEntry.putString("Tone", "calm");
        historyEntry.putString("Trend", "rising");
        historyEntry.putInt("RepeatCount", 2);
        historyEntry.putDouble("Urgency", 0.72D);
        history.add(historyEntry);
        frequencyState.put("History", history);
        state.put("report_frequency_state", frequencyState);
        root.put("observation_report_state", state);
        reportHandler.readNbt(root);

        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastWorkCycleSummary("observation:movement_hazard:level=caution:risk=58:pos=1,64,1");
        CompanionBrain brain = Mockito.mock(CompanionBrain.class);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getCompanionBrain()).thenReturn(brain);
        Mockito.when(companion.getBehaviorSettings()).thenReturn(settings);
        Mockito.when(brain.getObservationReportHandler()).thenReturn(reportHandler);

        List<String> context = new ContextResolver().recentObservationContext(companion, 3);
        assertTrue(context.stream().anyMatch(code -> code.startsWith("observation:movement_hazard:level=caution")));
        assertTrue(context.stream().anyMatch(code -> code.startsWith("observation:report:type=forecast")));
    }

    @Test
    void composesRecentDialogueRuntimeContextAcrossSystems() {
        ObservationReportHandler reportHandler = new ObservationReportHandler();
        NbtCompound root = new NbtCompound();
        NbtCompound state = new NbtCompound();
        NbtCompound frequencyState = new NbtCompound();
        NbtList history = new NbtList();
        NbtCompound historyEntry = new NbtCompound();
        historyEntry.putLong("Tick", 220L);
        historyEntry.putString("ReportCode", "observation:danger_surface:level=critical:reason=warden:severity=96");
        historyEntry.putString("Type", "danger_surface");
        historyEntry.putString("Channel", "alert");
        historyEntry.putString("Tone", "urgent");
        historyEntry.putString("Trend", "rising");
        historyEntry.putInt("RepeatCount", 1);
        historyEntry.putDouble("Urgency", 0.96D);
        history.add(historyEntry);
        frequencyState.put("History", history);
        state.put("report_frequency_state", frequencyState);
        root.put("observation_report_state", state);
        reportHandler.readNbt(root);

        LearningSystemManager manager = new LearningSystemManager();
        manager.engine().recordExplorationExperience("north", true, new BlockPos(8, 70, 8), "north_path", 80L, 200L);
        manager.engine().tick(24000L);

        AutonomousActivityController controller = new AutonomousActivityController(null, null, null, null);
        NbtCompound autonomyRoot = new NbtCompound();
        NbtCompound autonomyState = new NbtCompound();
        autonomyState.putString("CurrentActivityStatus", "autonomy:state:key=scan-report:action=observe_world:score=2.80");
        autonomyState.put("History", new NbtList());
        autonomyState.put("Events", new NbtList());
        autonomyState.put("Stats", new NbtList());
        autonomyState.put("Reserved", new NbtList());
        autonomyRoot.put("autonomous_state", autonomyState);
        controller.readNbt(autonomyRoot);

        AutoDailyRoutine routine = new AutoDailyRoutine();
        NbtCompound routineState = new NbtCompound();
        routineState.putString("routine_state", "ACTIVE");
        routineState.putString("routine_phase", "DUSK");
        routineState.putString("routine_activity", "RETURN_HOME");
        routineState.putString("routine_status", "routine:dusk:return_home");
        routineState.putString("routine_reason", "nightfall");
        routine.readNbt(routineState);

        LongTermGoalManager goalManager = new LongTermGoalManager();
        goalManager.setGoal(new LongTermGoalManager.LongTermGoal(
            "goal_house",
            "house_upgrade",
            "house",
            1,
            0,
            100L,
            0.6D,
            LongTermGoalManager.GoalCategory.BUILDING,
            LongTermGoalManager.GoalDifficulty.MEDIUM,
            "player_requested",
            5L,
            List.of(new LongTermGoalManager.GoalStep("step_build", "BUILD_STRUCTURE", "house_shell", 1, List.of(), false)),
            0.20D,
            120L,
            0,
            "",
            "house",
            "goal:progress:house:0.20",
            "house"
        ));

        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastWorkCycleSummary("observation:scan_area:filter=hostile:count=3:top=zombie");
        settings.setLastDialogueContextSummary("learning:report:test");
        CompanionBrain brain = Mockito.mock(CompanionBrain.class);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getCompanionBrain()).thenReturn(brain);
        Mockito.when(companion.getBehaviorSettings()).thenReturn(settings);
        Mockito.when(companion.getLearningSystemManager()).thenReturn(manager);
        Mockito.when(companion.getLongTermGoalManager()).thenReturn(goalManager);
        Mockito.when(brain.getObservationReportHandler()).thenReturn(reportHandler);
        Mockito.when(brain.getAutonomousActivityController()).thenReturn(controller);
        Mockito.when(brain.getAutoDailyRoutine()).thenReturn(routine);

        List<String> context = new ContextResolver().recentDialogueRuntimeContext(companion, List.of("memory:test"), 16);
        assertTrue(context.stream().anyMatch(code -> code.equals("memory:test")));
        assertTrue(context.stream().anyMatch(code -> code.startsWith("observation:report:type=danger_surface")));
        assertTrue(context.stream().anyMatch(code -> code.startsWith("learning:")));
        assertTrue(context.stream().anyMatch(code -> code.startsWith("autonomy:state:key=scan-report")));
        assertTrue(context.stream().anyMatch(code -> code.startsWith("routine:state:phase=dusk")));
        assertTrue(context.stream().anyMatch(code -> code.startsWith("goal:active:type=house_upgrade")));
    }
}
