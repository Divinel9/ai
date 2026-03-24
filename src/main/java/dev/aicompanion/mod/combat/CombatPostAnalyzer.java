package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class CombatPostAnalyzer {
    private float healthAtStart;
    private float healthAtEnd;
    private int damageDealt;
    private int damageTaken;
    private int killCount;
    private long fightStartTick;
    private long fightEndTick;
    private String enemyType;

    public String analyze(
        float healthAtStart,
        float healthAtEnd,
        int damageDealt,
        int damageTaken,
        int killCount,
        long durationTicks,
        String enemyType
    ) {
        this.healthAtStart = healthAtStart;
        this.healthAtEnd = healthAtEnd;
        this.damageDealt = damageDealt;
        this.damageTaken = damageTaken;
        this.killCount = killCount;
        this.fightStartTick = 0L;
        this.fightEndTick = durationTicks;
        this.enemyType = enemyType == null ? "unknown" : enemyType;
        return "combat:post_analysis:grade=" + computeGrade()
            + ":enemy=" + this.enemyType
            + ":strengths=" + identifyStrengths()
            + ":weaknesses=" + identifyWeaknesses()
            + ":duration=" + durationTicks;
    }

    public void startTracking(CompanionEntity companion, String enemyType) {
        this.healthAtStart = companion.getHealth();
        this.damageDealt = 0;
        this.damageTaken = 0;
        this.killCount = 0;
        this.fightStartTick = companion.getWorld().getTime();
        this.enemyType = enemyType == null ? "unknown" : enemyType;
    }

    public void recordDamageDealt(int amount) {
        this.damageDealt += Math.max(0, amount);
    }

    public void recordDamageTaken(int amount) {
        this.damageTaken += Math.max(0, amount);
    }

    public void recordKill() {
        this.killCount++;
    }

    public String execute(CompanionEntity companion) {
        try {
            this.healthAtEnd = companion.getHealth();
            this.fightEndTick = companion.getWorld().getTime();
            long duration = this.fightEndTick - this.fightStartTick;

            String grade = computeGrade();
            String strengths = identifyStrengths();
            String weaknesses = identifyWeaknesses();

            return "analysis:grade=" + grade
                + ":dealt=" + this.damageDealt
                + ":taken=" + this.damageTaken
                + ":kills=" + this.killCount
                + ":duration=" + duration
                + ":enemy=" + this.enemyType
                + ":strengths=" + strengths
                + ":weaknesses=" + weaknesses;
        } catch (Exception e) {
            return "analysis:error";
        }
    }

    private String computeGrade() {
        if (this.damageTaken == 0 && this.killCount > 0) return "S";
        double ratio = this.damageTaken > 0 ? (double) this.damageDealt / this.damageTaken : 10.0D;
        if (ratio >= 5.0D && this.killCount > 0) return "A";
        if (ratio >= 2.0D) return "B";
        if (ratio >= 1.0D) return "C";
        return "F";
    }

    private String identifyStrengths() {
        if (this.damageTaken == 0) return "perfect_defense";
        if (this.damageDealt > this.damageTaken * 3) return "high_damage";
        if (this.killCount >= 3) return "multi_kill";
        return "none";
    }

    private String identifyWeaknesses() {
        if (this.damageTaken > this.damageDealt) return "took_too_much_damage";
        float healthLost = this.healthAtStart - this.healthAtEnd;
        if (healthLost > this.healthAtStart * 0.5F) return "health_management";
        if (this.killCount == 0) return "no_kills";
        return "none";
    }

    public String getGrade() {
        return computeGrade();
    }

    public void reset() {
        this.healthAtStart = 0;
        this.healthAtEnd = 0;
        this.damageDealt = 0;
        this.damageTaken = 0;
        this.killCount = 0;
        this.fightStartTick = 0;
        this.fightEndTick = 0;
        this.enemyType = "unknown";
    }
}
