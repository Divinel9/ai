package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class AutoFoodConsumer {
    public static final double HUNGER_THRESHOLD = 14.0D;
    private static final Map<String, FoodChoice> FOOD_PRIORITY = createFoodPriority();

    public Optional<ItemStack> selectFood(CompanionEntity companion, int hungerLevel) {
        if (companion == null || companion.getInventoryController() == null || hungerLevel > HUNGER_THRESHOLD) {
            return Optional.empty();
        }
        InventoryController inventory = companion.getInventoryController();
        return FOOD_PRIORITY.entrySet().stream()
            .filter(entry -> inventory.countMatchingTarget(entry.getKey()) > 0)
            .max(Comparator.comparingDouble(entry -> entry.getValue().score()))
            .map(entry -> entry.getValue().stack().copy());
    }

    private static Map<String, FoodChoice> createFoodPriority() {
        Map<String, FoodChoice> priority = new LinkedHashMap<>();
        priority.put("golden_carrot", new FoodChoice(new ItemStack(Items.GOLDEN_CARROT), 0.95D));
        priority.put("cooked_beef", new FoodChoice(new ItemStack(Items.COOKED_BEEF), 0.90D));
        priority.put("bread", new FoodChoice(new ItemStack(Items.BREAD), 0.70D));
        priority.put("carrot", new FoodChoice(new ItemStack(Items.CARROT), 0.50D));
        return Map.copyOf(priority);
    }

    private record FoodChoice(ItemStack stack, double score) {
        private FoodChoice {
            stack = stack == null ? ItemStack.EMPTY : stack.copy();
            score = Math.max(0.0D, Math.min(1.0D, score));
        }
    }
}
