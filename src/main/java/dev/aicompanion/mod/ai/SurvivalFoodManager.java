package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public final class SurvivalFoodManager {
    private static final int LOW_FOOD_THRESHOLD = 6;
    private static final int CRITICAL_FOOD_THRESHOLD = 2;
    private static final int TICK_INTERVAL = 20;
    private static final int PLAYER_HUNGER_THRESHOLD = 10;
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "food:skip";
            }

            int foodCount = countFoodItems(companion);
            if (foodCount == 0) {
                return "food:warning:no_food";
            }

            if (foodCount <= CRITICAL_FOOD_THRESHOLD) {
                return "food:warning:critical_low:" + foodCount;
            }

            float healthPct = companion.getMaxHealth() > 0
                ? companion.getHealth() / companion.getMaxHealth() : 1.0F;
            if (healthPct < 0.7F) {
                String bestFood = selectBestFood(companion);
                if (bestFood != null) {
                    return "food:eating:" + bestFood;
                }
            }

            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner != null && owner.getHungerManager().getFoodLevel() <= PLAYER_HUNGER_THRESHOLD) {
                if (foodCount > LOW_FOOD_THRESHOLD) {
                    return "food:share_with_player";
                }
            }

            if (foodCount <= LOW_FOOD_THRESHOLD) {
                return "food:warning:low:" + foodCount;
            }

            return "food:ok:" + foodCount;
        } catch (Exception e) {
            return "food:error";
        }
    }

    private String selectBestFood(CompanionEntity companion) {
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        ItemStack offHand = companion.getStackInHand(Hand.OFF_HAND);

        if (isItem(mainHand, Items.ENCHANTED_GOLDEN_APPLE) || isItem(offHand, Items.ENCHANTED_GOLDEN_APPLE)) {
            return "enchanted_golden_apple";
        }
        if (isItem(mainHand, Items.GOLDEN_APPLE) || isItem(offHand, Items.GOLDEN_APPLE)) {
            return "golden_apple";
        }
        if (isItem(mainHand, Items.COOKED_BEEF) || isItem(offHand, Items.COOKED_BEEF)) {
            return "cooked_beef";
        }
        if (isItem(mainHand, Items.COOKED_PORKCHOP) || isItem(offHand, Items.COOKED_PORKCHOP)) {
            return "cooked_porkchop";
        }
        if (isItem(mainHand, Items.BREAD) || isItem(offHand, Items.BREAD)) {
            return "bread";
        }
        if (mainHand.getItem().getComponents().contains(net.minecraft.component.DataComponentTypes.FOOD)) return mainHand.getItem().toString();
        if (offHand.getItem().getComponents().contains(net.minecraft.component.DataComponentTypes.FOOD)) return offHand.getItem().toString();
        return null;
    }

    private boolean isItem(ItemStack stack, net.minecraft.item.Item item) {
        return !stack.isEmpty() && stack.getItem() == item;
    }

    private int countFoodItems(CompanionEntity companion) {
        int count = 0;
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (!mainHand.isEmpty() && mainHand.getItem().getComponents().contains(net.minecraft.component.DataComponentTypes.FOOD)) {
            count += mainHand.getCount();
        }
        ItemStack offHand = companion.getStackInHand(Hand.OFF_HAND);
        if (!offHand.isEmpty() && offHand.getItem().getComponents().contains(net.minecraft.component.DataComponentTypes.FOOD)) {
            count += offHand.getCount();
        }
        return count;
    }
}
