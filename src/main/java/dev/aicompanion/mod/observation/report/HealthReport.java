package dev.aicompanion.mod.observation.report;

public record HealthReport(int healthScore, int hungerScore, int recoveryScore, String condition) {
    public static HealthReport compile(float health, int hunger, boolean sheltered) {
        int healthScore = Math.max(0, Math.min(100, (int) Math.round(health * 5.0D)));
        int hungerScore = Math.max(0, Math.min(100, hunger * 5));
        int recovery = Math.max(0, Math.min(100, (healthScore + hungerScore) / 2 + (sheltered ? 10 : 0)));
        String condition = recovery >= 80 ? "healthy" : (recovery >= 50 ? "steady" : "recovering");
        return new HealthReport(healthScore, hungerScore, recovery, condition);
    }

    public String statusCode() {
        return "observation:report:health:health=" + this.healthScore + ":hunger=" + this.hungerScore + ":recovery=" + this.recoveryScore + ":condition=" + this.condition;
    }

    public String summary() {
        return "health=" + this.healthScore + ",recovery=" + this.recoveryScore + ",condition=" + this.condition;
    }
}
