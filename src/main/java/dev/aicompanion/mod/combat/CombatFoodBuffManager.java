package dev.aicompanion.mod.combat;

public final class CombatFoodBuffManager {
    public FoodBuffPlan choose(boolean lowHealth, boolean longFight, boolean fireThreat, int availableFoods) {
        String target = fireThreat ? "resist" : lowHealth ? "heal" : longFight ? "sustain" : "steady";
        boolean eatNow = availableFoods > 0 && (lowHealth || longFight || fireThreat);
        return new FoodBuffPlan(target, eatNow, availableFoods);
    }

    public record FoodBuffPlan(String target, boolean eatNow, int availableFoods) {
    }
}
