package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.CompanionBrain;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.PlayerStateSnapshot;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.learning.DemonstrationSample;
import dev.aicompanion.mod.learning.DemonstrationStore;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PlayerHabitAnalyzer;
import dev.aicompanion.mod.relationship.RelationshipState;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import dev.aicompanion.mod.task.auto.AutoDailyRoutine;
import dev.aicompanion.mod.task.longterm.LongTermGoalManager;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class ClaudeDialogueModelClientTest {
    @Test
    void buildsPromptWithProviderParityRuntimeQueueAndHabitContext() {
        ClaudeDialogueModelClient client = new ClaudeDialogueModelClient();
        World world = Mockito.mock(World.class);
        Mockito.when(world.getTime()).thenReturn(2400L);

        ServerPlayerEntity player = Mockito.mock(ServerPlayerEntity.class);
        Mockito.when(player.getName()).thenReturn(Text.literal("owner"));
        Mockito.when(player.getBlockPos()).thenReturn(new BlockPos(10, 64, 10));

        MemorySystem memorySystem = new MemorySystem();
        memorySystem.record(MemoryEventType.COMMAND, "owner requested patrol", 2, 80L, new BlockPos(8, 64, 8));
        memorySystem.record(MemoryEventType.OBSERVATION, "Recent companion reply: area looks dangerous", 2, 90L, new BlockPos(9, 64, 9));

        CompanionTaskQueue taskQueue = new CompanionTaskQueue();
        taskQueue.enqueue(new CompanionTask("PATROL_AREA", "patrol base", "test", new JsonObject(), 20L, ""));

        DemonstrationStore demonstrationStore = new DemonstrationStore();
        demonstrationStore.record(new DemonstrationSample("COMBAT_SUPPORT", "zombie", true, 100L, "test", new JsonObject()));

        PlayerHabitAnalyzer habitAnalyzer = new PlayerHabitAnalyzer();
        habitAnalyzer.recordCommand();

        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastDialogueContextSummary("observation:danger_surface:level=critical:reason=warden:severity=96");
        settings.setLastWorkCycleSummary("autonomy:state:key=patrol-base:action=patrol_area:score=2.00");
        settings.setLastAutonomousDecision("patrol-base");
        settings.setLastAutonomousDecisionReason("danger_pressure_high");
        settings.setLastDangerScore(0.82D);

        AutoDailyRoutine routine = new AutoDailyRoutine();
        NbtCompound routineState = new NbtCompound();
        routineState.putString("routine_state", "ACTIVE");
        routineState.putString("routine_phase", "DUSK");
        routineState.putString("routine_activity", "RETURN_HOME");
        routineState.putString("routine_status", "routine:dusk:return_home:reason=storm");
        routineState.putString("routine_reason", "storm_return");
        NbtList routineLogs = new NbtList();
        NbtCompound routineLog = new NbtCompound();
        routineLog.putLong("tick", 200L);
        routineLog.putLong("day", 2L);
        routineLog.putString("phase", "DUSK");
        routineLog.putString("activity", "RETURN_HOME");
        routineLog.putString("event", "select");
        routineLog.putString("status", "routine:dusk:return_home:reason=storm");
        routineLog.putDouble("score", 0.93D);
        routineLogs.add(routineLog);
        routineState.put("routine_logs", routineLogs);
        NbtList routineSummaries = new NbtList();
        NbtCompound routineSummary = new NbtCompound();
        routineSummary.putLong("day", 1L);
        routineSummary.putString("report", "daily_report:top=explore:weakest=guard");
        routineSummary.putString("top", "EXPLORE");
        routineSummary.putString("weakest", "GUARD");
        routineSummary.putInt("harvest", 4);
        routineSummary.putInt("mined", 7);
        routineSummary.putInt("combat", 2);
        routineSummary.putDouble("travel", 48.5D);
        routineSummaries.add(routineSummary);
        routineState.put("routine_summaries", routineSummaries);
        routine.readNbt(routineState);

        LongTermGoalManager goalManager = new LongTermGoalManager();
        goalManager.setGoal(new LongTermGoalManager.LongTermGoal(
            "goal_diamond",
            "equipment_upgrade",
            "diamond_set",
            6,
            2,
            100L,
            0.8D,
            LongTermGoalManager.GoalCategory.EQUIPMENT,
            LongTermGoalManager.GoalDifficulty.HARD,
            "player_requested",
            6L,
            List.of(new LongTermGoalManager.GoalStep("step_mine", "GATHER_RESOURCE", "diamond", 4, List.of(), false)),
            0.40D,
            120L,
            0,
            "",
            "diamond",
            "goal:progress:diamond_set:2/6:difficulty=hard",
            "diamond"
        ));
        goalManager.registerGoal(new LongTermGoalManager.LongTermGoal(
            "goal_house",
            "house_upgrade",
            "house",
            1,
            0,
            120L,
            0.6D,
            LongTermGoalManager.GoalCategory.BUILDING,
            LongTermGoalManager.GoalDifficulty.MEDIUM,
            "autonomous",
            7L,
            List.of(new LongTermGoalManager.GoalStep("step_build", "BUILD_STRUCTURE", "house_shell", 1, List.of(), false)),
            0.10D,
            120L,
            0,
            "",
            "house",
            "goal:progress:house:0.10",
            "house"
        ));
        CompanionBrain brain = Mockito.mock(CompanionBrain.class);
        Mockito.when(brain.getAutoDailyRoutine()).thenReturn(routine);

        CompanionPerceptionSnapshot perception = new CompanionPerceptionSnapshot(
            List.of("zombie"),
            List.of("chest"),
            1,
            0,
            0,
            0,
            2,
            0,
            0,
            1,
            0,
            "thunder",
            true,
            14.0F,
            20,
            6.0D,
            true,
            Optional.of(new PlayerStateSnapshot(new BlockPos(10, 64, 10), 18.0F, 17, false, true)),
            Optional.of(new BlockPos(11, 64, 11)),
            Optional.of(new BlockPos(13, 64, 13)),
            Optional.empty(),
            Optional.of(new BlockPos(9, 63, 9)),
            Optional.empty(),
            Optional.empty(),
            new BlockPos(12, 64, 12)
        );

        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getDisplayName()).thenReturn(Text.literal("buddy"));
        Mockito.when(companion.getWorld()).thenReturn(world);
        Mockito.when(companion.getBlockPos()).thenReturn(new BlockPos(12, 64, 12));
        Mockito.when(companion.getMemorySystem()).thenReturn(memorySystem);
        Mockito.when(companion.getBehaviorSettings()).thenReturn(settings);
        Mockito.when(companion.getPerceptionSnapshot()).thenReturn(perception);
        Mockito.when(companion.getRelationshipState()).thenReturn(new RelationshipState());
        Mockito.when(companion.getTaskQueue()).thenReturn(taskQueue);
        Mockito.when(companion.getDemonstrationStore()).thenReturn(demonstrationStore);
        Mockito.when(companion.getHabitAnalyzer()).thenReturn(habitAnalyzer);
        Mockito.when(companion.getCompanionBrain()).thenReturn(brain);
        Mockito.when(companion.getLongTermGoalManager()).thenReturn(goalManager);

        DialogueContext context = new DialogueContext(companion, player, "지금 뭐 하고 있어")
            .withMemories(List.of("memory:test"))
            .withRuntimeContext(List.of(
                "observation:danger_surface:level=critical:reason=warden:severity=96",
                "autonomy:state:key=patrol-base:action=patrol_area:score=2.00",
                "routine:state:phase=dusk:mode=active:activity=return_home:status=routine_dusk_return_home_reason=storm",
                "goal:active:type=equipment_upgrade:category=equipment:target=diamond_set:difficulty=hard:progress=4/10:next=diamond"
            ))
            .withEmotion(EmotionState.ALERT, 0.8D)
            .withSocialStyle(SocialStyle.FAITHFUL)
            .withRelationship(55, "동행");

        JsonObject prompt = client.buildUserPromptJsonForTest(context);

        assertTrue(containsString(prompt.getAsJsonArray("available_actions"), "PATROL_AREA"));
        assertEquals("PATROL_AREA", prompt.getAsJsonArray("task_queue").get(0).getAsJsonObject().get("action").getAsString());
        assertTrue(prompt.getAsJsonArray("learned_demonstrations").get(0).getAsString().contains("COMBAT_SUPPORT:zombie"));
        assertEquals(1, prompt.getAsJsonObject("habit_profile").get("command_count").getAsInt());
        assertEquals("faithful", prompt.get("social_style").getAsString());
        assertEquals(55, prompt.get("trust_level").getAsInt());
        assertEquals("동행", prompt.get("player_nickname").getAsString());
        assertTrue(prompt.get("runtime_context_summary").getAsString().contains("observation:danger_surface"));
        assertEquals("critical", prompt.getAsJsonObject("runtime_context").getAsJsonObject("observation").get("level").getAsString());
        assertEquals("patrol_area", prompt.getAsJsonObject("runtime_context").getAsJsonObject("autonomy").get("action").getAsString());
        assertEquals("memory:test", prompt.getAsJsonArray("relevant_memories").get(0).getAsString());
        assertTrue(prompt.getAsJsonArray("dialogue_history").size() >= 1);
        assertEquals("patrol-base", prompt.getAsJsonObject("behavior_state").get("last_autonomous_decision").getAsString());
        assertEquals("zombie", prompt.getAsJsonObject("perception_snapshot").getAsJsonArray("nearby_entities").get(0).getAsString());
        assertEquals("12,64,12", prompt.getAsJsonObject("perception_snapshot").get("anchor_pos").getAsString());
        assertEquals("10,64,10", prompt.getAsJsonObject("perception_snapshot").getAsJsonObject("player_state").get("block_pos").getAsString());
        assertTrue(prompt.getAsJsonArray("daily_routine_context").size() >= 3);
        assertTrue(prompt.get("daily_routine_summary").getAsString().contains("routine:state"));
        assertTrue(prompt.getAsJsonArray("long_term_goal_context").get(0).getAsString().startsWith("goal:active:"));
        assertTrue(prompt.get("long_term_goal_summary").getAsString().contains("goal:active"));
    }

    private static boolean containsString(JsonArray array, String expected) {
        for (int index = 0; index < array.size(); index++) {
            if (expected.equals(array.get(index).getAsString())) {
                return true;
            }
        }
        return false;
    }
}
