package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Long-term goal management for autonomous behavior.
 * Manages goals like "collect 64 iron", "build a house", "reach level 30".
 */
public final class AutonomousGoalEngine {
    private static final int MAX_GOALS = 16;
    private static final long STALE_GOAL_TICKS = 24000L * 3;
    private static final long EVALUATION_INTERVAL_TICKS = 100L;
    private static final String NBT_KEY_GOALS = "autonomous_goals";

    private final List<GoalEntry> goals = new ArrayList<>();
    private long lastEvaluationTick;

    public int addGoal(String name, String type, int targetAmount, double urgency) {
        try {
            if (name == null || name.isBlank()) return -1;
            if (goals.size() >= MAX_GOALS) return -2;
            if (goals.stream().anyMatch(g -> g.name.equals(name))) return -3;
            goals.add(new GoalEntry(name, type == null ? "generic" : type, targetAmount,
                0, urgency, 0.5D, System.currentTimeMillis()));
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public int updateProgress(String goalName, int progressDelta) {
        try {
            if (goalName == null) return -1;
            for (int i = 0; i < goals.size(); i++) {
                GoalEntry g = goals.get(i);
                if (g.name.equals(goalName)) {
                    g.currentProgress = Math.min(g.targetAmount, g.currentProgress + progressDelta);
                    if (g.currentProgress >= g.targetAmount) {
                        goals.remove(i);
                        return 2; // completed
                    }
                    return 1; // progress updated
                }
            }
            return -2; // not found
        } catch (Exception e) {
            return -99;
        }
    }

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastEvaluationTick < EVALUATION_INTERVAL_TICKS) return 0;
            lastEvaluationTick = gameTime;

            abandonStaleGoals(gameTime);
            return goals.size();
        } catch (Exception e) {
            return -99;
        }
    }

    public Optional<GoalEntry> getHighestPriorityGoal() {
        try {
            return goals.stream()
                .max(Comparator.comparingDouble(g -> g.urgency * g.reward));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public List<GoalEntry> getAllGoals() {
        return Collections.unmodifiableList(goals);
    }

    public int removeGoal(String name) {
        try {
            if (name == null) return -1;
            boolean removed = goals.removeIf(g -> g.name.equals(name));
            return removed ? 0 : -2;
        } catch (Exception e) {
            return -99;
        }
    }

    private void abandonStaleGoals(long gameTime) {
        goals.removeIf(g -> {
            long age = gameTime - g.createdTick;
            return age > STALE_GOAL_TICKS && g.getProgressRatio() < 0.1D;
        });
    }

    public void writeNbt(NbtCompound root) {
        try {
            NbtList list = new NbtList();
            for (GoalEntry g : goals) {
                NbtCompound entry = new NbtCompound();
                entry.putString("Name", g.name);
                entry.putString("Type", g.type);
                entry.putInt("Target", g.targetAmount);
                entry.putInt("Progress", g.currentProgress);
                entry.putDouble("Urgency", g.urgency);
                entry.putDouble("Reward", g.reward);
                entry.putLong("Created", g.createdTick);
                list.add(entry);
            }
            root.put(NBT_KEY_GOALS, list);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[AutonomousGoalEngine] Swallowed exception", ignored);
        }
    }

    public void readNbt(NbtCompound root) {
        try {
            goals.clear();
            if (!root.contains(NBT_KEY_GOALS, NbtElement.LIST_TYPE)) return;
            NbtList list = root.getList(NBT_KEY_GOALS, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size() && i < MAX_GOALS; i++) {
                NbtCompound entry = list.getCompound(i);
                GoalEntry g = new GoalEntry(
                    entry.getString("Name"),
                    entry.getString("Type"),
                    entry.getInt("Target"),
                    entry.getInt("Progress"),
                    entry.getDouble("Urgency"),
                    entry.getDouble("Reward"),
                    entry.getLong("Created")
                );
                goals.add(g);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[AutonomousGoalEngine] Swallowed exception", ignored);
        }
    }

    public static final class GoalEntry {
        final String name;
        final String type;
        final int targetAmount;
        int currentProgress;
        final double urgency;
        final double reward;
        final long createdTick;

        GoalEntry(String name, String type, int targetAmount, int currentProgress,
                  double urgency, double reward, long createdTick) {
            this.name = name;
            this.type = type;
            this.targetAmount = targetAmount;
            this.currentProgress = currentProgress;
            this.urgency = urgency;
            this.reward = reward;
            this.createdTick = createdTick;
        }

        public String getName() { return name; }
        public String getType() { return type; }
        public int getTargetAmount() { return targetAmount; }
        public int getCurrentProgress() { return currentProgress; }
        public double getUrgency() { return urgency; }
        public double getReward() { return reward; }

        public double getProgressRatio() {
            return targetAmount > 0 ? (double) currentProgress / targetAmount : 0.0D;
        }
    }
}
