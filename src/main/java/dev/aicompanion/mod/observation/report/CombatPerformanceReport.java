package dev.aicompanion.mod.observation.report;

import java.util.Locale;

public final class CombatPerformanceReport {
    private int kills;
    private int deaths;
    private String favoriteWeapon = "none";
    private String hardestFight = "none";
    private int damageDealt;
    private int damageTaken;

    public String generate(int kills, int deaths, String weapon, String hardest, int dealt, int taken) {
        try {
            this.kills = Math.max(0, kills);
            this.deaths = Math.max(0, deaths);
            this.favoriteWeapon = weapon == null || weapon.isBlank() ? "none" : weapon.trim();
            this.hardestFight = hardest == null || hardest.isBlank() ? "none" : hardest.trim();
            this.damageDealt = Math.max(0, dealt);
            this.damageTaken = Math.max(0, taken);
            return statusCode();
        } catch (Exception e) {
            return "report:combat_performance:error";
        }
    }

    public String getKdRatio() {
        if (this.deaths == 0) {
            return this.kills > 0 ? String.valueOf(this.kills) + ".0" : "0.0";
        }
        return String.format(Locale.ROOT, "%.1f", (double) this.kills / this.deaths);
    }

    public String summary() {
        return String.format(Locale.ROOT,
            "K/D: %s, weapon: %s, hardest: %s, dealt: %d, taken: %d.",
            getKdRatio(), this.favoriteWeapon, this.hardestFight, this.damageDealt, this.damageTaken);
    }

    public String statusCode() {
        return "report:combat_performance:kd=" + getKdRatio()
            + ":kills=" + this.kills
            + ":deaths=" + this.deaths
            + ":weapon=" + this.favoriteWeapon
            + ":hardest=" + this.hardestFight;
    }
}
