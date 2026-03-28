package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Balance work and rest. Track fatigue. Force rest when exhausted.
 * Productivity drops with fatigue.
 */
public final class WorkRestBalancer {

    private static final int TICK_INTERVAL = 40;
    private static final double MAX_FATIGUE = 100.0;
    private static final double FATIGUE_PER_WORK_TICK = 0.05;
    private static final double FATIGUE_PER_COMBAT_TICK = 0.15;
    private static final double REST_RECOVERY_RATE = 0.2;
    private static final double IDLE_RECOVERY_RATE = 0.08;
    private static final double EXHAUSTION_THRESHOLD = 80.0;
    private static final double RESTED_THRESHOLD = 20.0;
    private static final String NBT_KEY = "WorkRestBalancer";

    private double fatigue;
    private int tickTimer;
    private boolean forceResting;
    private long totalWorkTicks;
    private long totalRestTicks;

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

            if (this.forceResting) {
                recover(REST_RECOVERY_RATE);
                this.totalRestTicks += TICK_INTERVAL;
                if (this.fatigue <= RESTED_THRESHOLD) {
                    this.forceResting = false;
                    companion.getBehaviorSettings().setLastWorkCycleSummary("rest:recovered");
                }
            } else {
                boolean working = companion.getTarget() != null || snapshot.isDangerous();
                if (working) {
                    double rate = snapshot.nearbyHostileCount() > 0 ? FATIGUE_PER_COMBAT_TICK : FATIGUE_PER_WORK_TICK;
                    addFatigue(rate * TICK_INTERVAL);
                    this.totalWorkTicks += TICK_INTERVAL;
                } else {
                    recover(IDLE_RECOVERY_RATE);
                    this.totalRestTicks += TICK_INTERVAL;
                }

                if (this.fatigue >= EXHAUSTION_THRESHOLD) {
                    this.forceResting = true;
                    companion.getBehaviorSettings().setLastWorkCycleSummary("rest:exhausted");
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[WorkRestBalancer] Swallowed exception", e); // silently handle
        }
    }

    private void addFatigue(double amount) {
        this.fatigue = Math.min(MAX_FATIGUE, this.fatigue + amount);
    }

    private void recover(double rate) {
        this.fatigue = Math.max(0.0, this.fatigue - rate);
    }

    public String evaluate(CompanionEntity companion) {
        try {
            String level;
            if (this.fatigue >= EXHAUSTION_THRESHOLD) level = "exhausted";
            else if (this.fatigue >= 50.0) level = "tired";
            else if (this.fatigue >= RESTED_THRESHOLD) level = "normal";
            else level = "rested";

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "fatigue:" + level + ":" + String.format("%.0f", this.fatigue));
            return "fatigue:" + level;
        } catch (Exception e) {
            return "fatigue:error";
        }
    }

    public double getFatigue() {
        return this.fatigue;
    }

    public boolean isExhausted() {
        return this.fatigue >= EXHAUSTION_THRESHOLD;
    }

    public boolean isForceResting() {
        return this.forceResting;
    }

    public double getProductivityMultiplier() {
        if (this.fatigue >= EXHAUSTION_THRESHOLD) return 0.5;
        if (this.fatigue >= 60.0) return 0.7;
        if (this.fatigue >= 40.0) return 0.85;
        return 1.0;
    }

    public double getWorkRestRatio() {
        long total = this.totalWorkTicks + this.totalRestTicks;
        return total > 0 ? (double) this.totalWorkTicks / total : 0.5;
    }

    public void forceRest() {
        this.forceResting = true;
    }

    public void resetFatigue() {
        this.fatigue = 0.0;
        this.forceResting = false;
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putDouble("Fatigue", this.fatigue);
        nbt.putLong("WorkTicks", this.totalWorkTicks);
        nbt.putLong("RestTicks", this.totalRestTicks);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.fatigue = nbt.contains("Fatigue") ? nbt.getDouble("Fatigue") : 0.0;
        this.totalWorkTicks = nbt.contains("WorkTicks") ? nbt.getLong("WorkTicks") : 0L;
        this.totalRestTicks = nbt.contains("RestTicks") ? nbt.getLong("RestTicks") : 0L;
    }
}
