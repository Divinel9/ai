package dev.aicompanion.mod.tutorial;

import net.minecraft.nbt.NbtCompound;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Tracks and persists tutorial progress per companion via NBT.
 */
public final class TutorialProgressTracker {
    private static final String NBT_KEY = "TutorialProgress";
    private static final String COMPLETED_KEY = "Completed";
    private static final String CURRENT_STEP_KEY = "CurrentStep";
    private static final String TIME_SPENT_PREFIX = "TimeSpent_";
    private static final String START_TICK_PREFIX = "StartTick_";

    private final Set<TutorialStep> completed = EnumSet.noneOf(TutorialStep.class);
    private final Map<TutorialStep, Long> timeSpentTicks = new EnumMap<>(TutorialStep.class);
    private final Map<TutorialStep, Long> stepStartTick = new EnumMap<>(TutorialStep.class);
    private TutorialStep currentStep = TutorialStep.SUMMON;

    public TutorialStep currentStep() {
        return this.currentStep;
    }

    public boolean isCompleted(TutorialStep step) {
        return this.completed.contains(step);
    }

    public boolean allCompleted() {
        return this.completed.size() >= TutorialStep.values().length;
    }

    /**
     * Returns completion percentage (0..100).
     */
    public int completionPercent() {
        int total = TutorialStep.values().length;
        if (total == 0) return 100;
        return (this.completed.size() * 100) / total;
    }

    /**
     * Returns time spent on a step in ticks.
     */
    public long timeSpentTicks(TutorialStep step) {
        return this.timeSpentTicks.getOrDefault(step, 0L);
    }

    /**
     * Mark a step as completed and advance to the next.
     */
    public boolean completeStep(TutorialStep step) {
        if (this.completed.contains(step)) {
            return false;
        }
        this.completed.add(step);
        TutorialStep next = step.next();
        if (next != null) {
            this.currentStep = next;
        }
        return true;
    }

    /**
     * Called every tick to accumulate time on the current step.
     */
    public void tick(long worldTick) {
        if (this.currentStep == null || allCompleted()) {
            return;
        }
        Long start = this.stepStartTick.get(this.currentStep);
        if (start == null) {
            this.stepStartTick.put(this.currentStep, worldTick);
        } else {
            long elapsed = worldTick - start;
            this.timeSpentTicks.put(this.currentStep, elapsed);
        }
    }

    public void writeNbt(NbtCompound parent) {
        NbtCompound nbt = new NbtCompound();
        StringBuilder sb = new StringBuilder();
        for (TutorialStep step : this.completed) {
            if (!sb.isEmpty()) sb.append(',');
            sb.append(step.name());
        }
        nbt.putString(COMPLETED_KEY, sb.toString());
        nbt.putString(CURRENT_STEP_KEY, this.currentStep != null ? this.currentStep.name() : "");
        for (Map.Entry<TutorialStep, Long> entry : this.timeSpentTicks.entrySet()) {
            nbt.putLong(TIME_SPENT_PREFIX + entry.getKey().name(), entry.getValue());
        }
        for (Map.Entry<TutorialStep, Long> entry : this.stepStartTick.entrySet()) {
            nbt.putLong(START_TICK_PREFIX + entry.getKey().name(), entry.getValue());
        }
        parent.put(NBT_KEY, nbt);
    }

    public void readNbt(NbtCompound parent) {
        if (!parent.contains(NBT_KEY)) {
            return;
        }
        NbtCompound nbt = parent.getCompound(NBT_KEY);
        this.completed.clear();
        String completedStr = nbt.getString(COMPLETED_KEY);
        if (!completedStr.isEmpty()) {
            for (String name : completedStr.split(",")) {
                TutorialStep step = TutorialStep.fromName(name.trim(), null);
                if (step != null) {
                    this.completed.add(step);
                }
            }
        }
        String currentName = nbt.getString(CURRENT_STEP_KEY);
        this.currentStep = TutorialStep.fromName(currentName, TutorialStep.SUMMON);

        this.timeSpentTicks.clear();
        this.stepStartTick.clear();
        for (TutorialStep step : TutorialStep.values()) {
            String timeKey = TIME_SPENT_PREFIX + step.name();
            if (nbt.contains(timeKey)) {
                this.timeSpentTicks.put(step, nbt.getLong(timeKey));
            }
            String startKey = START_TICK_PREFIX + step.name();
            if (nbt.contains(startKey)) {
                this.stepStartTick.put(step, nbt.getLong(startKey));
            }
        }
    }
}
