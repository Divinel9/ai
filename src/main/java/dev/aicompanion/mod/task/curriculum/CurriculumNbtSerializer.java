package dev.aicompanion.mod.task.curriculum;

import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class CurriculumNbtSerializer {
    private static final String CURRENT_KEY = "CurrentGoal";
    private static final String CURRENT_STARTED_KEY = "CurrentStartedAt";
    private static final String PLANNED_KEY = "PlannedGoals";
    private static final String HISTORY_KEY = "History";
    private static final String PREF_KEY = "Preferences";
    private static final String EVENTS_KEY = "Events";
    private static final String LAST_TICK_KEY = "LastTick";
    private static final String LAST_ENVIRONMENT_KEY = "LastEnvironment";
    private static final String DIFFICULTY_BIAS_KEY = "DifficultyBias";
    private static final String LAST_PROGRESS_KEY = "LastProgress";
    private static final String LAST_MILESTONE_KEY = "LastMilestone";
    private static final String LAST_DIFFICULTY_KEY = "LastDifficulty";

    public NbtCompound serialize(AutoCurriculumEngine engine) {
        NbtCompound root = new NbtCompound();
        if (engine == null) {
            return root;
        }
        if (engine.currentGoal() != null) {
            root.put(CURRENT_KEY, serializeGoal(engine.currentGoal()));
        }
        root.putLong(CURRENT_STARTED_KEY, engine.currentGoalStartedAt());
        root.put(PLANNED_KEY, serializeGoals(engine.plannedGoals()));
        root.put(HISTORY_KEY, serializeHistory(engine.history()));
        root.put(PREF_KEY, serializePreferences(engine.playerPreferences()));
        root.put(EVENTS_KEY, serializeEvents(engine.events()));
        root.putLong(LAST_TICK_KEY, engine.lastTickValue());
        root.putString(LAST_ENVIRONMENT_KEY, engine.lastEnvironmentSignature());
        root.putInt(DIFFICULTY_BIAS_KEY, engine.difficultyBias());
        root.putString(LAST_PROGRESS_KEY, engine.progressCode());
        root.putString(LAST_MILESTONE_KEY, engine.milestoneCode());
        root.putString(LAST_DIFFICULTY_KEY, engine.difficultyCode());
        return root;
    }

    public void deserialize(NbtCompound nbt, AutoCurriculumEngine engine) {
        if (nbt == null || engine == null) {
            return;
        }
        CurriculumGoal currentGoal = nbt.contains(CURRENT_KEY, NbtElement.COMPOUND_TYPE) ? deserializeGoal(nbt.getCompound(CURRENT_KEY)) : null;
        List<CurriculumGoal> plannedGoals = nbt.contains(PLANNED_KEY, NbtElement.LIST_TYPE) ? deserializeGoals(nbt.getList(PLANNED_KEY, NbtElement.COMPOUND_TYPE)) : List.of();
        List<CurriculumHistoryEntry> history = nbt.contains(HISTORY_KEY, NbtElement.LIST_TYPE) ? deserializeHistory(nbt.getList(HISTORY_KEY, NbtElement.COMPOUND_TYPE)) : List.of();
        Map<SkillRegistry.SkillCategory, Double> preferences = nbt.contains(PREF_KEY, NbtElement.COMPOUND_TYPE) ? deserializePreferences(nbt.getCompound(PREF_KEY)) : Map.of();
        List<AutoCurriculumEngine.CurriculumEventRecord> events = nbt.contains(EVENTS_KEY, NbtElement.LIST_TYPE) ? deserializeEvents(nbt.getList(EVENTS_KEY, NbtElement.COMPOUND_TYPE)) : List.of();
        engine.restoreState(
            currentGoal,
            nbt.contains(CURRENT_STARTED_KEY, NbtElement.LONG_TYPE) ? nbt.getLong(CURRENT_STARTED_KEY) : 0L,
            plannedGoals,
            history,
            preferences,
            events,
            nbt.contains(LAST_TICK_KEY, NbtElement.LONG_TYPE) ? nbt.getLong(LAST_TICK_KEY) : 0L,
            nbt.getString(LAST_ENVIRONMENT_KEY),
            nbt.contains(DIFFICULTY_BIAS_KEY, NbtElement.INT_TYPE) ? nbt.getInt(DIFFICULTY_BIAS_KEY) : 0,
            nbt.getString(LAST_PROGRESS_KEY),
            nbt.getString(LAST_MILESTONE_KEY),
            nbt.getString(LAST_DIFFICULTY_KEY)
        );
    }

    private static NbtCompound serializeGoal(CurriculumGoal goal) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Description", goal.description());
        nbt.putString("Category", goal.category().name());
        nbt.putInt("Difficulty", goal.difficulty());
        nbt.put("Required", serializeStrings(goal.requiredSkills()));
        nbt.put("Reward", serializeStrings(goal.rewardSkills()));
        nbt.putString("Status", goal.status().name());
        return nbt;
    }

    private static CurriculumGoal deserializeGoal(NbtCompound nbt) {
        if (nbt == null) {
            return null;
        }
        SkillRegistry.SkillCategory category;
        CurriculumGoal.GoalStatus status;
        try {
            category = SkillRegistry.SkillCategory.valueOf(nbt.getString("Category").toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            category = SkillRegistry.SkillCategory.UTILITY;
        }
        try {
            status = CurriculumGoal.GoalStatus.valueOf(nbt.getString("Status").toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            status = CurriculumGoal.GoalStatus.PENDING;
        }
        return new CurriculumGoal(
            nbt.getString("Description"),
            category,
            nbt.contains("Difficulty", NbtElement.INT_TYPE) ? nbt.getInt("Difficulty") : 1,
            deserializeStrings(nbt.getList("Required", NbtElement.STRING_TYPE)),
            deserializeStrings(nbt.getList("Reward", NbtElement.STRING_TYPE)),
            status
        );
    }

    private static NbtList serializeGoals(List<CurriculumGoal> goals) {
        NbtList list = new NbtList();
        if (goals == null) {
            return list;
        }
        for (CurriculumGoal goal : goals) {
            list.add(serializeGoal(goal));
        }
        return list;
    }

    private static List<CurriculumGoal> deserializeGoals(NbtList list) {
        List<CurriculumGoal> goals = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            CurriculumGoal goal = deserializeGoal(list.getCompound(index));
            if (goal != null) {
                goals.add(goal);
            }
        }
        return List.copyOf(goals);
    }

    private static NbtList serializeHistory(List<CurriculumHistoryEntry> history) {
        NbtList list = new NbtList();
        if (history == null) {
            return list;
        }
        for (CurriculumHistoryEntry entry : history) {
            NbtCompound nbt = new NbtCompound();
            nbt.put("Goal", serializeGoal(entry.goal()));
            nbt.putBoolean("Success", entry.success());
            nbt.putLong("Duration", entry.durationMs());
            nbt.putLong("Timestamp", entry.timestamp());
            nbt.putString("FailureReason", entry.failureReason());
            list.add(nbt);
        }
        return list;
    }

    private static List<CurriculumHistoryEntry> deserializeHistory(NbtList list) {
        List<CurriculumHistoryEntry> history = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            NbtCompound nbt = list.getCompound(index);
            history.add(new CurriculumHistoryEntry(
                deserializeGoal(nbt.getCompound("Goal")),
                nbt.getBoolean("Success"),
                nbt.getLong("Duration"),
                nbt.getLong("Timestamp"),
                nbt.getString("FailureReason")
            ));
        }
        return List.copyOf(history);
    }

    private static NbtCompound serializePreferences(Map<SkillRegistry.SkillCategory, Double> preferences) {
        NbtCompound nbt = new NbtCompound();
        if (preferences == null) {
            return nbt;
        }
        preferences.forEach((category, value) -> nbt.putDouble(category.name(), value));
        return nbt;
    }

    private static Map<SkillRegistry.SkillCategory, Double> deserializePreferences(NbtCompound nbt) {
        Map<SkillRegistry.SkillCategory, Double> preferences = new EnumMap<>(SkillRegistry.SkillCategory.class);
        for (SkillRegistry.SkillCategory category : SkillRegistry.SkillCategory.values()) {
            preferences.put(category, nbt.contains(category.name(), NbtElement.DOUBLE_TYPE) ? nbt.getDouble(category.name()) : AutoCurriculumEngine.DEFAULT_PREFERENCE);
        }
        return preferences;
    }

    private static NbtList serializeEvents(List<AutoCurriculumEngine.CurriculumEventRecord> events) {
        NbtList list = new NbtList();
        if (events == null) {
            return list;
        }
        for (AutoCurriculumEngine.CurriculumEventRecord event : events) {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("Event", event.event().name());
            nbt.putString("Code", event.code());
            nbt.putLong("Tick", event.tick());
            list.add(nbt);
        }
        return list;
    }

    private static List<AutoCurriculumEngine.CurriculumEventRecord> deserializeEvents(NbtList list) {
        List<AutoCurriculumEngine.CurriculumEventRecord> events = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            NbtCompound nbt = list.getCompound(index);
            AutoCurriculumEngine.CurriculumEvent event;
            try {
                event = AutoCurriculumEngine.CurriculumEvent.valueOf(nbt.getString("Event").toUpperCase(Locale.ROOT));
            } catch (RuntimeException exception) {
                event = AutoCurriculumEngine.CurriculumEvent.GOAL_GENERATED;
            }
            events.add(new AutoCurriculumEngine.CurriculumEventRecord(event, nbt.getString("Code"), nbt.getLong("Tick")));
        }
        return List.copyOf(events);
    }

    private static NbtList serializeStrings(List<String> values) {
        NbtList list = new NbtList();
        if (values == null) {
            return list;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                list.add(NbtString.of(value));
            }
        }
        return list;
    }

    private static List<String> deserializeStrings(NbtList list) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            values.add(list.getString(index));
        }
        return List.copyOf(values);
    }
}
