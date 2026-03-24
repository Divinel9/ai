package dev.aicompanion.mod.util;
public final class HealthUtils {
    private HealthUtils() {}
    public static int percent(float health, float maxHealth) {
        return maxHealth <= 0 ? 0 : Math.round(health / maxHealth * 100);
    }
    public static String tier(float health, float maxHealth) {
        int pct = percent(health, maxHealth);
        if (pct > 70) return "healthy";
        if (pct > 30) return "wounded";
        return "critical";
    }
    public static boolean isCritical(float health, float maxHealth) {
        return percent(health, maxHealth) <= 20;
    }
}
