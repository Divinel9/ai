package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Internal mood system affecting all decisions.
 * Good mood = more productive. Bad mood = more cautious.
 */
public final class CompanionMoodEngine {

    private static final int TICK_INTERVAL = 100;
    private static final double MOOD_MIN = -1.0;
    private static final double MOOD_MAX = 1.0;
    private static final double DECAY_RATE = 0.01;
    private static final double TASK_SUCCESS_BOOST = 0.15;
    private static final double TASK_FAILURE_PENALTY = 0.1;
    private static final double COMBAT_PENALTY = 0.2;
    private static final double REST_BOOST = 0.05;
    private static final double HUNGRY_PENALTY = 0.03;
    private static final double LOW_HEALTH_PENALTY = 0.05;
    private static final String NBT_KEY = "CompanionMood";

    private double mood; // -1.0 (terrible) to 1.0 (excellent)
    private int tickTimer;
    private MoodLevel currentLevel = MoodLevel.NEUTRAL;

    public void tick(CompanionEntity companion) {
        try {
            this.tickTimer++;
            if (this.tickTimer < TICK_INTERVAL) {
                return;
            }
            this.tickTimer = 0;

            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) {
                return;
            }

            applyEnvironmentalEffects(snapshot);
            decayTowardNeutral();
            updateLevel();

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "mood:" + this.currentLevel.name().toLowerCase() + ":" + String.format("%.2f", this.mood));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CompanionMoodEngine] Swallowed exception", e); // silently handle
        }
    }

    private void applyEnvironmentalEffects(CompanionPerceptionSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        if (snapshot.isCompanionHungry()) {
            adjustMood(-HUNGRY_PENALTY);
        }
        if (snapshot.isCompanionLowHealth()) {
            adjustMood(-LOW_HEALTH_PENALTY);
        }
        if (snapshot.isDangerous()) {
            adjustMood(-COMBAT_PENALTY * 0.5);
        }
        if (!snapshot.isDangerous() && !snapshot.isNight()) {
            adjustMood(REST_BOOST);
        }
    }

    private void decayTowardNeutral() {
        if (this.mood > 0) {
            this.mood = Math.max(0.0, this.mood - DECAY_RATE);
        } else if (this.mood < 0) {
            this.mood = Math.min(0.0, this.mood + DECAY_RATE);
        }
    }

    private void updateLevel() {
        if (this.mood >= 0.6) this.currentLevel = MoodLevel.EXCELLENT;
        else if (this.mood >= 0.2) this.currentLevel = MoodLevel.GOOD;
        else if (this.mood >= -0.2) this.currentLevel = MoodLevel.NEUTRAL;
        else if (this.mood >= -0.6) this.currentLevel = MoodLevel.LOW;
        else this.currentLevel = MoodLevel.TERRIBLE;
    }

    public void adjustMood(double delta) {
        this.mood = Math.max(MOOD_MIN, Math.min(MOOD_MAX, this.mood + delta));
        updateLevel();
    }

    public void onTaskSuccess() {
        adjustMood(TASK_SUCCESS_BOOST);
    }

    public void onTaskFailure() {
        adjustMood(-TASK_FAILURE_PENALTY);
    }

    public void onCombat() {
        adjustMood(-COMBAT_PENALTY);
    }

    public double getMood() {
        return this.mood;
    }

    public MoodLevel getLevel() {
        return this.currentLevel;
    }

    public double getProductivityMultiplier() {
        return switch (this.currentLevel) {
            case EXCELLENT -> 1.2;
            case GOOD -> 1.1;
            case NEUTRAL -> 1.0;
            case LOW -> 0.9;
            case TERRIBLE -> 0.75;
        };
    }

    public double getCautiousnessMultiplier() {
        return switch (this.currentLevel) {
            case EXCELLENT -> 0.8;
            case GOOD -> 0.9;
            case NEUTRAL -> 1.0;
            case LOW -> 1.2;
            case TERRIBLE -> 1.5;
        };
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putDouble("Mood", this.mood);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.mood = nbt.contains("Mood") ? nbt.getDouble("Mood") : 0.0;
        updateLevel();
    }

    public enum MoodLevel {
        EXCELLENT,
        GOOD,
        NEUTRAL,
        LOW,
        TERRIBLE
    }
}
