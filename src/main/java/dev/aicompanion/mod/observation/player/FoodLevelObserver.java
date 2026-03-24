package dev.aicompanion.mod.observation.player;

import net.minecraft.entity.player.PlayerEntity;

public final class FoodLevelObserver {
    public static final int HUNGER_WARNING_LEVEL = 6;
    private static final int STARVING_LEVEL = 0;

    public FoodReport observeFoodLevel(PlayerEntity player) {
        if (player == null) {
            return observeFoodLevel(20, 5.0F);
        }
        return observeFoodLevel(player.getHungerManager().getFoodLevel(), player.getHungerManager().getSaturationLevel());
    }

    static FoodReport observeFoodLevel(int hungerLevel, float saturation) {
        boolean starving = hungerLevel <= STARVING_LEVEL;
        boolean warning = hungerLevel <= HUNGER_WARNING_LEVEL;
        return new FoodReport(Math.max(0, hungerLevel), Math.max(0.0F, saturation), warning, starving);
    }

    public record FoodReport(int hungerLevel, float saturation, boolean warning, boolean starving) {}
}
