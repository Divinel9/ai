package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.personality.PersonalityContextProvider;
import dev.aicompanion.mod.ai.personality.PersonalityData;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.GatherController;
import dev.aicompanion.mod.memory.HabitProfile;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.relationship.RelationshipState;
import dev.aicompanion.mod.task.auto.AutoDailyRoutine;
import dev.aicompanion.mod.task.longterm.LongTermGoalManager;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class DialoguePromptPayloadSupport {
    private DialoguePromptPayloadSupport() {
    }

    static JsonObject createPromptRoot(DialogueContext context) {
        JsonObject root = new JsonObject();
        if (context == null || context.player() == null || context.companion() == null) {
            return root;
        }
        root.addProperty("player_name", context.player().getName().getString());
        root.addProperty("companion_name", context.companion().getDisplayName().getString());
        root.addProperty("world_time", context.companion().getWorld().getTime());
        root.addProperty("player_message", context.message());
        root.addProperty("player_position", formatBlockPos(context.player().getBlockPos()));
        root.addProperty("companion_position", formatBlockPos(context.companion().getBlockPos()));
        root.addProperty("default_survival_mode", true);
        appendGatherContext(root, context.companion());
        appendRoutineContext(root, context.companion());
        appendGoalContext(root, context.companion());
        JsonObject runtimeContext = DialogueRuntimeContextEncoder.buildRuntimeContext(context.runtimeContextCodes());
        if (!runtimeContext.entrySet().isEmpty()) {
            root.add("runtime_context", runtimeContext);
        }
        if (context.relevantMemories() != null && !context.relevantMemories().isEmpty()) {
            JsonArray relevantMemories = new JsonArray();
            context.relevantMemories().forEach(relevantMemories::add);
            root.add("relevant_memories", relevantMemories);
        }
        if (context.runtimeContextCodes() != null && !context.runtimeContextCodes().isEmpty()) {
            root.addProperty("runtime_context_summary", DialogueRuntimeContextEncoder.summarizeRuntimeContext(context.runtimeContextCodes()));
        }
        root.addProperty("emotion_state", context.emotionState() == null ? "calm" : context.emotionState().name().toLowerCase(java.util.Locale.ROOT));
        root.addProperty("emotion_intensity", context.emotionIntensity());
        root.addProperty("social_style", context.socialStyle() == null ? "adaptive" : context.socialStyle().promptKey());
        root.addProperty("trust_level", context.trustLevel());
        if (context.playerNickname() != null && !context.playerNickname().isBlank()) {
            root.addProperty("player_nickname", context.playerNickname());
        }
        root.add("relationship_state", buildRelationshipState(context.companion().getRelationshipState()));
        // Personality context from PersonalityContextProvider
        PersonalityContextProvider personalityContextProvider = new PersonalityContextProvider();
        PersonalityData personalityData = new PersonalityData(context.companion().getPersonalityType(), 0L);
        Map<String, String> personalityContext = personalityContextProvider.buildContext(personalityData);
        JsonObject personalityJson = new JsonObject();
        personalityContext.forEach(personalityJson::addProperty);
        root.add("personality_context", personalityJson);
        return root;
    }

    static JsonArray buildAvailableActions() {
        JsonArray array = new JsonArray();
        array.add("FOLLOW_PLAYER");
        array.add("GUARD_AREA");
        array.add("PATROL_AREA");
        array.add("WAIT");
        array.add("OBSERVE_WORLD");
        array.add("EXPLORE_AREA");
        array.add("RECOVER_TO_SAFETY");
        array.add("COMBAT_SUPPORT");
        array.add("GATHER_RESOURCE");
        array.add("DELIVER_ITEMS_TO_PLAYER");
        array.add("TAKE_ITEMS_FROM_PLAYER");
        array.add("STORE_ITEMS_IN_CONTAINER");
        array.add("RETRIEVE_ITEMS_FROM_CONTAINER");
        array.add("EQUIP_ITEM");
        array.add("DROP_ITEMS");
        array.add("SORT_INVENTORY");
        array.add("PREPARE_FARMLAND");
        array.add("PLANT_CROPS");
        array.add("HARVEST_RIPE_CROPS");
        array.add("FEED_ANIMALS");
        array.add("BREED_ANIMALS");
        array.add("SHEAR_SHEEP");
        array.add("MILK_COW");
        array.add("OPEN_VILLAGER_TRADE");
        array.add("TOGGLE_BLOCK");
        array.add("RING_BELL");
        array.add("PLAY_JUKEBOX");
        array.add("CRAFT_RECIPE");
        array.add("SMELT_ITEMS");
        array.add("BUILD_STRUCTURE");
        array.add("DIG_TERRAIN");
        array.add("ADJUST_TALKATIVENESS");
        array.add("ADJUST_AUTONOMY");
        array.add("ADJUST_AGGRESSION");
        array.add("SET_ASK_BEFORE_BUILDING");
        array.add("SET_TEACH_MODE");
        array.add("SET_LEARNING_MODE");
        array.add("REPORT_STATUS");
        array.add("REPORT_INVENTORY");
        array.add("CHAT");
        return array;
    }

    static JsonArray buildTaskQueue(CompanionEntity companion) {
        JsonArray tasks = new JsonArray();
        if (companion == null || companion.getTaskQueue() == null) {
            return tasks;
        }
        companion.getTaskQueue().snapshot().stream().limit(4).forEach(task -> {
            JsonObject json = new JsonObject();
            json.addProperty("id", task.id());
            json.addProperty("action", task.actionId());
            json.addProperty("goal", task.goal());
            json.addProperty("source", task.source());
            json.addProperty("status", task.status().name());
            json.add("params", task.params());
            tasks.add(json);
        });
        return tasks;
    }

    static JsonArray buildLearnedDemonstrations(CompanionEntity companion) {
        JsonArray learned = new JsonArray();
        if (companion == null || companion.getDemonstrationStore() == null) {
            return learned;
        }
        companion.getDemonstrationStore().summarizeTopPatterns(4).forEach(learned::add);
        return learned;
    }

    static JsonArray buildDialogueHistory(CompanionEntity companion) {
        JsonArray history = new JsonArray();
        if (companion == null || companion.getMemorySystem() == null) {
            return history;
        }
        companion.getMemorySystem().snapshot().stream()
            .sorted(java.util.Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .filter(event -> event.type() == dev.aicompanion.mod.memory.MemoryEventType.COMMAND
                || (event.type() == dev.aicompanion.mod.memory.MemoryEventType.OBSERVATION
                    && event.summary().startsWith("Recent companion reply: ")))
            .limit(6)
            .forEach(event -> {
                JsonObject item = new JsonObject();
                item.addProperty("type", event.type().name());
                item.addProperty("summary", event.summary());
                item.addProperty("game_time", event.gameTime());
                history.add(item);
            });
        return history;
    }

    static JsonObject buildHabitProfile(CompanionEntity companion) {
        JsonObject json = new JsonObject();
        if (companion == null || companion.getHabitAnalyzer() == null) {
            return json;
        }
        HabitProfile profile = companion.getHabitAnalyzer().snapshot();
        json.addProperty("exploration_style", profile.explorationStyle());
        json.addProperty("autonomy_preference", profile.autonomyPreference());
        json.addProperty("combat_confidence", profile.combatConfidence());
        json.addProperty("home_style", profile.homeStyle());
        json.addProperty("sprint_ratio", profile.sprintRatio());
        json.addProperty("sneak_ratio", profile.sneakRatio());
        json.addProperty("combat_ratio", profile.combatRatio());
        json.addProperty("base_affinity", profile.baseAffinity());
        json.addProperty("command_count", profile.commandCount());
        return json;
    }

    static JsonObject buildRelationshipState(RelationshipState state) {
        JsonObject json = new JsonObject();
        if (state == null) {
            return json;
        }
        json.addProperty("trust", state.trust());
        json.addProperty("familiarity", state.familiarity());
        json.addProperty("cooperation", state.cooperation());
        return json;
    }

    private static void appendGatherContext(JsonObject root, CompanionEntity companion) {
        if (root == null || companion == null || companion.getCompanionBrain() == null) {
            return;
        }
        GatherController gatherController = companion.getCompanionBrain().getGatherController();
        if (gatherController == null) {
            return;
        }
        long currentTick = companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        root.addProperty("gather_report", gatherController.getGatherReport());
        root.addProperty("gather_context_summary", gatherController.buildGatherContext());
        JsonObject gatherContext = new JsonObject();
        for (Map.Entry<String, String> entry : gatherController.getGatherContextForDialogue(currentTick).entrySet()) {
            if (entry.getKey() != null && !entry.getKey().isBlank() && entry.getValue() != null && !entry.getValue().isBlank()) {
                gatherContext.addProperty(entry.getKey(), entry.getValue());
            }
        }
        if (!gatherContext.entrySet().isEmpty()) {
            root.add("gather_context", gatherContext);
        }
    }

    private static void appendRoutineContext(JsonObject root, CompanionEntity companion) {
        if (root == null || companion == null || companion.getCompanionBrain() == null) {
            return;
        }
        AutoDailyRoutine routine = companion.getCompanionBrain().getAutoDailyRoutine();
        if (routine == null) {
            return;
        }
        JsonArray routineContext = new JsonArray();
        routine.dialogueContextCodes(companion, 6).forEach(routineContext::add);
        if (routineContext.isEmpty()) {
            return;
        }
        root.add("daily_routine_context", routineContext);
        root.addProperty("daily_routine_summary", DialogueRuntimeContextEncoder.summarizeRuntimeContext(
            routine.dialogueContextCodes(companion, 4)
        ));
    }

    private static void appendGoalContext(JsonObject root, CompanionEntity companion) {
        if (root == null || companion == null) {
            return;
        }
        LongTermGoalManager goalManager = companion.getLongTermGoalManager();
        if (goalManager == null) {
            return;
        }
        JsonArray goalContext = new JsonArray();
        goalManager.dialogueContextCodes(6).forEach(goalContext::add);
        if (goalContext.isEmpty()) {
            return;
        }
        root.add("long_term_goal_context", goalContext);
        root.addProperty("long_term_goal_summary", DialogueRuntimeContextEncoder.summarizeRuntimeContext(
            goalManager.dialogueContextCodes(4)
        ));
    }

    static String formatBlockPos(BlockPos pos) {
        if (pos == null) {
            return "";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }
}
