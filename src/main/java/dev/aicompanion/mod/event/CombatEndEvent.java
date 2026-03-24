package dev.aicompanion.mod.event;

/**
 * Fired when combat ends.
 * Contains outcome (victory/defeat), damage dealt and taken, and combat duration in ticks.
 */
public final class CombatEndEvent extends CompanionEvent {
    private final boolean victory;
    private final float damageDealt;
    private final float damageTaken;
    private final long durationTicks;

    public CombatEndEvent(String source, boolean victory, float damageDealt, float damageTaken, long durationTicks) {
        super(source, "combat_end", false);
        this.victory = victory;
        this.damageDealt = damageDealt;
        this.damageTaken = damageTaken;
        this.durationTicks = durationTicks;
    }

    public boolean isVictory() {
        return this.victory;
    }

    public float getDamageDealt() {
        return this.damageDealt;
    }

    public float getDamageTaken() {
        return this.damageTaken;
    }

    public long getDurationTicks() {
        return this.durationTicks;
    }

    public double getDurationSeconds() {
        return this.durationTicks / 20.0D;
    }

    @Override
    public String toString() {
        return "CombatEndEvent[victory=" + this.victory + ", dealt=" + this.damageDealt
                + ", taken=" + this.damageTaken + ", duration=" + getDurationSeconds() + "s]";
    }
}
