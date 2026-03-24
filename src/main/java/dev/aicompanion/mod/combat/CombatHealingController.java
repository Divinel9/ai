package dev.aicompanion.mod.combat;

public final class CombatHealingController {
    private static final double EMERGENCY_HEALTH_RATIO = 0.35D;
    private static final double POTION_HEALTH_RATIO = 0.45D;
    private static final double FOOD_HEALTH_RATIO = 0.60D;

    public HealingPlan plan(
        double health,
        double maxHealth,
        boolean bossPressure,
        boolean hasWitherOrDarkness,
        int milkCount,
        int goldenAppleCount,
        int potionCount,
        int foodCount
    ) {
        double safeMaxHealth = Math.max(1.0D, maxHealth);
        double healthRatio = Math.max(0.0D, health / safeMaxHealth);
        if (hasWitherOrDarkness && milkCount > 0) {
            return new HealingPlan(true, "milk_bucket", 0.0F, "combat:heal:cleanse", true);
        }
        if (healthRatio <= EMERGENCY_HEALTH_RATIO && goldenAppleCount > 0) {
            return new HealingPlan(true, "golden_apple", bossPressure ? 10.0F : 8.0F, "combat:heal:golden_apple", false);
        }
        if (healthRatio <= POTION_HEALTH_RATIO && potionCount > 0) {
            return new HealingPlan(true, "potion", 6.0F, "combat:heal:potion", false);
        }
        if (healthRatio <= FOOD_HEALTH_RATIO && foodCount > 0 && !bossPressure) {
            return new HealingPlan(true, "food", 4.0F, "combat:heal:food", false);
        }
        return HealingPlan.none();
    }

    public record HealingPlan(
        boolean shouldHeal,
        String inventoryTarget,
        float healAmount,
        String summaryCode,
        boolean clearsStatus
    ) {
        public static HealingPlan none() {
            return new HealingPlan(false, "", 0.0F, "", false);
        }
    }
}
