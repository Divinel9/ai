package dev.aicompanion.mod.task.goal;

import dev.aicompanion.mod.relationship.RelationshipState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class GoalTracker {
    static final int MAX_CONCURRENT_GOALS = 3;
    static final int GOAL_COMPLETE_REWARD = 3;
    static final double FALLBACK_RATIO = 0.5D;
    private static final String GOALS_KEY = "Goals";
    private static final String GOAL_ID_KEY = "GoalId";
    private static final String DESCRIPTION_KEY = "Description";
    private static final String TARGET_METRIC_KEY = "TargetMetric";
    private static final String TARGET_VALUE_KEY = "TargetValue";
    private static final String CURRENT_VALUE_KEY = "CurrentValue";
    private static final String CREATED_TICK_KEY = "CreatedTick";
    private static final String PRIORITY_KEY = "Priority";
    private final List<LongTermGoal> activeGoals = new ArrayList<>();
    private final GoalHistory history = new GoalHistory();

    public boolean addGoal(LongTermGoal goal) {
        if (goal == null || getGoal(goal.goalId()).isPresent() || this.activeGoals.size() >= MAX_CONCURRENT_GOALS) {
            return false;
        }
        this.activeGoals.add(goal);
        sortActiveGoals();
        return true;
    }

    public boolean removeGoal(String goalId) {
        return this.activeGoals.removeIf(goal -> goal.goalId().equals(goalId));
    }

    public List<LongTermGoal> getActiveGoals() {
        sortActiveGoals();
        return List.copyOf(this.activeGoals);
    }

    public Optional<LongTermGoal> getGoal(String goalId) {
        return this.activeGoals.stream().filter(goal -> goal.goalId().equals(goalId)).findFirst();
    }

    public Optional<LongTermGoal> getHighestPriorityGoal() {
        sortActiveGoals();
        return this.activeGoals.stream().findFirst();
    }

    public String updateProgress(String goalId, int newValue) {
        Optional<LongTermGoal> found = getGoal(goalId);
        if (found.isEmpty()) {
            return null;
        }
        LongTermGoal previous = found.get();
        if (previous.isComplete()) {
            return "goal:complete:" + goalId;
        }
        LongTermGoal updated = previous.withCurrentValue(newValue);
        replaceGoal(updated);
        return "goal:progress:" + goalId + ":current=" + Math.max(0, newValue);
    }

    public String emitProgressStatus(String goalId) {
        Optional<LongTermGoal> found = getGoal(goalId);
        if (found.isEmpty()) {
            return "task:goal_progress:name=unknown:progress=0";
        }
        LongTermGoal goal = found.get();
        int progressPercent = (int) Math.round(goal.progress() * 100.0D);
        return "task:goal_progress:name=" + goal.goalId() + ":progress=" + Math.max(0, progressPercent);
    }

    public void onGoalComplete(String goalId, RelationshipState relationship) {
        Optional<LongTermGoal> found = getGoal(goalId);
        if (found.isEmpty()) {
            return;
        }
        if (relationship != null) {
            for (int i = 0; i < GOAL_COMPLETE_REWARD; i++) {
                relationship.onTaskResumed();
            }
        }
        this.history.addToHistory(found.get(), "complete", found.get().createdTick());
        removeGoal(goalId);
    }

    public String goalRewardStatusCode() {
        return "goal:reward:cooperation:+" + GOAL_COMPLETE_REWARD;
    }

    public String failGoal(String goalId, String reason) {
        Optional<LongTermGoal> found = getGoal(goalId);
        if (found.isEmpty()) {
            return null;
        }
        LongTermGoal original = found.get();
        removeGoal(goalId);
        this.history.addToHistory(original, "failed", original.createdTick());
        LongTermGoal fallback = createFallbackGoal(original);
        addGoal(fallback);
        return "goal:failed:" + goalId + ":alternative:" + fallback.goalId();
    }

    LongTermGoal createFallbackGoal(LongTermGoal original) {
        int fallbackTarget = Math.max(1, (int) Math.floor(original.targetValue() * FALLBACK_RATIO));
        return new LongTermGoal(
            original.goalId() + "_fallback",
            original.description(),
            original.targetMetric(),
            fallbackTarget,
            Math.min(original.currentValue(), fallbackTarget),
            original.createdTick(),
            original.priority()
        );
    }

    public static LongTermGoal createGoalFromIntent(String metric, int targetValue) {
        String normalizedMetric = metric == null || metric.isBlank() ? "goal" : metric.trim().toLowerCase(Locale.ROOT);
        GoalPriority priority = switch (normalizedMetric) {
            case "shelter", "home", "survival" -> GoalPriority.SURVIVAL;
            case "explore", "village", "map" -> GoalPriority.EXPLORATION;
            case "house", "build", "structure" -> GoalPriority.BUILDING;
            default -> GoalPriority.RESOURCE;
        };
        return new LongTermGoal(
            normalizedMetric + "_" + Math.max(1, targetValue),
            "goal:" + normalizedMetric,
            normalizedMetric,
            Math.max(1, targetValue),
            0,
            0L,
            priority
        );
    }

    public NbtCompound saveToNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList goals = new NbtList();
        for (LongTermGoal goal : this.activeGoals) {
            goals.add(goalToNbt(goal));
        }
        nbt.put(GOALS_KEY, goals);
        return nbt;
    }

    public void loadFromNbt(NbtCompound nbt) {
        this.activeGoals.clear();
        if (nbt == null || !nbt.contains(GOALS_KEY, NbtElement.LIST_TYPE)) {
            return;
        }
        NbtList list = nbt.getList(GOALS_KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            this.activeGoals.add(goalFromNbt(list.getCompound(i)));
        }
        sortActiveGoals();
    }

    static NbtCompound goalToNbt(LongTermGoal goal) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString(GOAL_ID_KEY, goal.goalId());
        nbt.putString(DESCRIPTION_KEY, goal.description());
        nbt.putString(TARGET_METRIC_KEY, goal.targetMetric());
        nbt.putInt(TARGET_VALUE_KEY, goal.targetValue());
        nbt.putInt(CURRENT_VALUE_KEY, goal.currentValue());
        nbt.putLong(CREATED_TICK_KEY, goal.createdTick());
        nbt.putString(PRIORITY_KEY, goal.priority().name());
        return nbt;
    }

    static LongTermGoal goalFromNbt(NbtCompound nbt) {
        return new LongTermGoal(
            nbt.getString(GOAL_ID_KEY),
            nbt.getString(DESCRIPTION_KEY),
            nbt.getString(TARGET_METRIC_KEY),
            nbt.getInt(TARGET_VALUE_KEY),
            nbt.getInt(CURRENT_VALUE_KEY),
            nbt.getLong(CREATED_TICK_KEY),
            GoalPriority.valueOf(nbt.getString(PRIORITY_KEY))
        );
    }

    public String cancelGoal(String goalId) {
        Optional<LongTermGoal> found = getGoal(goalId);
        if (found.isEmpty()) {
            return null;
        }
        removeGoal(goalId);
        this.history.addToHistory(found.get(), "cancelled", found.get().createdTick());
        return "goal:cancelled:" + goalId;
    }

    public String modifyGoalTarget(String goalId, int newTarget) {
        Optional<LongTermGoal> found = getGoal(goalId);
        if (found.isEmpty()) {
            return null;
        }
        replaceGoal(found.get().withTargetValue(newTarget));
        return "goal:modified:" + goalId + ":target=" + Math.max(0, newTarget);
    }

    public GoalHistory history() {
        return this.history;
    }

    private void replaceGoal(LongTermGoal updated) {
        for (int i = 0; i < this.activeGoals.size(); i++) {
            if (this.activeGoals.get(i).goalId().equals(updated.goalId())) {
                this.activeGoals.set(i, updated);
                sortActiveGoals();
                return;
            }
        }
    }

    private void sortActiveGoals() {
        this.activeGoals.sort(Comparator
            .comparingInt((LongTermGoal goal) -> goal.priority().level())
            .thenComparingLong(LongTermGoal::createdTick));
    }
}
