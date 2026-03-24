package dev.aicompanion.mod.event;

import net.minecraft.entity.Entity;

/**
 * Fired when the companion enters combat.
 * Contains the target entity, assessed threat level, and companion health at engagement.
 */
public final class CombatStartEvent extends CompanionEvent {
    private final Entity target;
    private final double threatLevel;
    private final float companionHealth;

    public CombatStartEvent(String source, Entity target, double threatLevel, float companionHealth) {
        super(source, "combat_start", true);
        this.target = target;
        this.threatLevel = threatLevel;
        this.companionHealth = companionHealth;
    }

    public Entity getTarget() {
        return this.target;
    }

    public double getThreatLevel() {
        return this.threatLevel;
    }

    public float getCompanionHealth() {
        return this.companionHealth;
    }

    public boolean isHighThreat() {
        return this.threatLevel >= 0.7D;
    }

    @Override
    public String toString() {
        String targetName = this.target != null ? this.target.getName().getString() : "unknown";
        return "CombatStartEvent[target=" + targetName + ", threat=" + this.threatLevel
                + ", health=" + this.companionHealth + "]";
    }
}
