package dev.aicompanion.mod.combat;

import java.util.Optional;

public final class CombatFatigueTracker {
    static final int FATIGUE_THRESHOLD = 5;
    static final int EXHAUSTION_THRESHOLD = 10;
    static final int REST_TICKS = 6000;
    private int combatCount;
    private long lastCombatTick = Long.MIN_VALUE;
    static final long FATIGUE_WARNING_TICKS = 1200L;
    static final String FATIGUE_WARNING_CODE = "combat.fatigue";
    static final long FATIGUE_SEVERE_TICKS = 2400L;
    static final String FATIGUE_SEVERE_CODE = "combat.fatigue_severe";

    public void recordCombat(long currentTick) {
        if (currentTick - this.lastCombatTick >= REST_TICKS) {
            this.combatCount = 0;
        }
        this.combatCount++;
        this.lastCombatTick = currentTick;
    }

    public Optional<String> checkFatigue(long currentTick) {
        if (currentTick - this.lastCombatTick >= REST_TICKS) {
            this.combatCount = 0;
            return Optional.empty();
        }
        if (this.combatCount >= EXHAUSTION_THRESHOLD) return Optional.of("combat:fatigue:exhausted");
        if (this.combatCount >= FATIGUE_THRESHOLD) return Optional.of("combat:fatigue:tired");
        return Optional.empty();
    }

    public int getCombatCount() {
        return this.combatCount;
    }

    public void reset() {
        this.combatCount = 0;
        this.lastCombatTick = Long.MIN_VALUE;
    }

    public String emitFatigueWarning(long combatDurationTicks) {
        if (combatDurationTicks >= FATIGUE_SEVERE_TICKS) {
            return FATIGUE_SEVERE_CODE;
        }
        if (combatDurationTicks >= FATIGUE_WARNING_TICKS) {
            return FATIGUE_WARNING_CODE;
        }
        return "combat.fatigue.none";
    }
}
