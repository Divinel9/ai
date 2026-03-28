package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Learning goal system.
 * Tracks learning goals like "fight creepers better" or "find diamonds"
 * and self-improves through experience tracking.
 */
public final class AutonomousLearningGoal {
    private static final int MAX_LEARNING_GOALS = 16;
    private static final long EVALUATION_INTERVAL_TICKS = 400L;
    private static final int MIN_ATTEMPTS_FOR_MASTERY = 10;
    private static final double MASTERY_THRESHOLD = 0.7D;
    private static final String NBT_KEY = "learning_goals";

    private final Map<String, LearningRecord> learningGoals = new LinkedHashMap<>();
    private long lastEvaluationTick;

    public int addLearningGoal(String skill, String description) {
        try {
            if (skill == null || skill.isBlank()) return -1;
            if (learningGoals.size() >= MAX_LEARNING_GOALS && !learningGoals.containsKey(skill)) {
                return -2;
            }
            learningGoals.putIfAbsent(skill, new LearningRecord(skill, description == null ? "" : description));
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public int recordOutcome(String skill, boolean success) {
        try {
            if (skill == null) return -1;
            LearningRecord record = learningGoals.get(skill);
            if (record == null) return -2;
            record.totalAttempts++;
            if (success) record.successCount++;
            return record.isMastered() ? 2 : 1;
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

            int mastered = 0;
            for (LearningRecord record : learningGoals.values()) {
                if (record.isMastered()) mastered++;
            }
            if (mastered > 0) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "learning:mastered=" + mastered + ":total=" + learningGoals.size());
            }
            return mastered;
        } catch (Exception e) {
            return -99;
        }
    }

    public Optional<LearningRecord> getWeakestSkill() {
        try {
            return learningGoals.values().stream()
                .filter(r -> !r.isMastered())
                .min(Comparator.comparingDouble(LearningRecord::getSuccessRate));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public List<LearningRecord> getAllGoals() {
        return Collections.unmodifiableList(new ArrayList<>(learningGoals.values()));
    }

    public int removeLearningGoal(String skill) {
        try {
            return learningGoals.remove(skill) != null ? 0 : -1;
        } catch (Exception e) {
            return -99;
        }
    }

    public void writeNbt(NbtCompound root) {
        try {
            NbtList list = new NbtList();
            for (LearningRecord r : learningGoals.values()) {
                NbtCompound entry = new NbtCompound();
                entry.putString("Skill", r.skill);
                entry.putString("Desc", r.description);
                entry.putInt("Attempts", r.totalAttempts);
                entry.putInt("Success", r.successCount);
                list.add(entry);
            }
            root.put(NBT_KEY, list);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[AutonomousLearningGoal] Swallowed exception", ignored);
        }
    }

    public void readNbt(NbtCompound root) {
        try {
            learningGoals.clear();
            if (!root.contains(NBT_KEY, NbtElement.LIST_TYPE)) return;
            NbtList list = root.getList(NBT_KEY, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size() && i < MAX_LEARNING_GOALS; i++) {
                NbtCompound entry = list.getCompound(i);
                LearningRecord r = new LearningRecord(
                    entry.getString("Skill"), entry.getString("Desc"));
                r.totalAttempts = entry.getInt("Attempts");
                r.successCount = entry.getInt("Success");
                learningGoals.put(r.skill, r);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[AutonomousLearningGoal] Swallowed exception", ignored);
        }
    }

    public static final class LearningRecord {
        final String skill;
        final String description;
        int totalAttempts;
        int successCount;

        LearningRecord(String skill, String description) {
            this.skill = skill;
            this.description = description;
        }

        public String getSkill() { return skill; }
        public String getDescription() { return description; }
        public int getTotalAttempts() { return totalAttempts; }
        public int getSuccessCount() { return successCount; }

        public double getSuccessRate() {
            return totalAttempts > 0 ? (double) successCount / totalAttempts : 0.0D;
        }

        public boolean isMastered() {
            return totalAttempts >= MIN_ATTEMPTS_FOR_MASTERY
                && getSuccessRate() >= MASTERY_THRESHOLD;
        }
    }
}
