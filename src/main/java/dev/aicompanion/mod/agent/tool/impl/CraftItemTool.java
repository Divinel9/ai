package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * 동료 인벤토리의 재료를 사용하여 아이템을 제작합니다.
 * 3x3 레시피의 경우 근처(4블록 이내)에 작업대가 필요합니다.
 */
public final class CraftItemTool {

    private static final int CRAFTING_TABLE_RANGE = 4;

    private CraftItemTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "craft_item",
            "재료가 있으면 아이템을 제작합니다. 재료가 부족하면 무엇이 필요한지 알려줍니다.",
            List.of(
                ToolParam.required("item_id", "string", "제작할 아이템 ID (예: minecraft:wooden_pickaxe)"),
                ToolParam.optional("count", "integer", "제작할 개수 (기본값 1)")
            ),
            CraftItemTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        if (companion.getWorld().getServer() == null) {
            return new ToolResult("", "craft_item", false, "서버 없음");
        }

        String itemId = params.get("item_id").getAsString();
        int requestedCount = params.has("count") ? Math.max(1, params.get("count").getAsInt()) : 1;

        Item targetItem;
        try {
            Identifier identifier = Identifier.of(itemId);
            if (!Registries.ITEM.containsId(identifier)) {
                return new ToolResult("", "craft_item", false, "알 수 없는 아이템: " + itemId);
            }
            targetItem = Registries.ITEM.get(identifier);
        } catch (Exception e) {
            return new ToolResult("", "craft_item", false, "알 수 없는 아이템: " + itemId);
        }

        RecipeManager recipeManager = companion.getWorld().getServer().getRecipeManager();
        Optional<RecipeMatch> recipeMatch = findRecipe(recipeManager, companion, targetItem);
        if (recipeMatch.isEmpty()) {
            return new ToolResult("", "craft_item", false, "제작 레시피를 찾을 수 없음: " + itemId);
        }

        RecipeMatch recipe = recipeMatch.get();

        // Check crafting table proximity for 3x3 recipes (more than 4 ingredients)
        if (recipe.ingredients().size() > 4 && !hasCraftingTableNearby(companion)) {
            return new ToolResult("", "craft_item", false,
                "3x3 레시피에는 작업대가 필요합니다. 주변 " + CRAFTING_TABLE_RANGE + "블록 이내에 작업대가 없음");
        }

        int craftOperations = (int) Math.ceil((double) requestedCount / Math.max(1, recipe.output().getCount()));
        Map<Item, Integer> requiredItems = resolveRequiredItems(recipe.ingredients(), craftOperations);
        if (requiredItems.isEmpty()) {
            return new ToolResult("", "craft_item", false, "재료 해석 실패: " + itemId);
        }

        InventoryController inv = companion.getInventoryController();
        List<String> missing = new ArrayList<>();
        for (Map.Entry<Item, Integer> entry : requiredItems.entrySet()) {
            int available = inv.getCount(entry.getKey());
            if (available < entry.getValue()) {
                missing.add(itemId(entry.getKey()) + " x" + (entry.getValue() - available));
            }
        }
        if (!missing.isEmpty()) {
            return new ToolResult("", "craft_item", false, "재료 부족: " + String.join(", ", missing));
        }

        // Consume materials from companion inventory
        for (Map.Entry<Item, Integer> entry : requiredItems.entrySet()) {
            inv.consume(entry.getKey(), entry.getValue());
        }

        // Add crafted items to companion inventory
        int craftedCount = recipe.output().getCount() * craftOperations;
        inv.add(new ItemStack(targetItem, craftedCount));
        return new ToolResult("", "craft_item", true, itemId + " 제작 완료: " + craftedCount + "개");
    }

    private static boolean hasCraftingTableNearby(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(
            center.add(-CRAFTING_TABLE_RANGE, -CRAFTING_TABLE_RANGE, -CRAFTING_TABLE_RANGE),
            center.add(CRAFTING_TABLE_RANGE, CRAFTING_TABLE_RANGE, CRAFTING_TABLE_RANGE)
        )) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.CRAFTING_TABLE)) {
                return true;
            }
        }
        return false;
    }

    private static Optional<RecipeMatch> findRecipe(RecipeManager recipeManager, CompanionEntity companion, Item targetItem) {
        for (Object entry : getAllRecipesViaReflection(recipeManager)) {
            Object recipe = unwrapRecipe(entry);
            if (recipe == null || !isSupportedCraftRecipe(recipe)) {
                continue;
            }
            ItemStack output = extractRecipeOutput(recipe, companion, recipeManager);
            if (output.isEmpty() || output.getItem() != targetItem) {
                continue;
            }
            List<Ingredient> ingredients = extractIngredients(recipe);
            if (!ingredients.isEmpty()) {
                return Optional.of(new RecipeMatch(output, ingredients));
            }
        }
        return Optional.empty();
    }

    private static boolean isSupportedCraftRecipe(Object recipe) {
        String recipeClass = recipe.getClass().getSimpleName().toLowerCase();
        return !recipeClass.contains("smelt")
            && !recipeClass.contains("blast")
            && !recipeClass.contains("smok")
            && !recipeClass.contains("campfire");
    }

    @SuppressWarnings("unchecked")
    private static Collection<Object> getAllRecipesViaReflection(RecipeManager recipeManager) {
        try {
            Method m = recipeManager.getClass().getMethod("values");
            Object result = m.invoke(recipeManager);
            if (result instanceof Collection<?> c) {
                return (Collection<Object>) c;
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.trace("Reflection probe for recipe values() failed", exception);
        }
        return List.of();
    }

    private static Object unwrapRecipe(Object recipeEntry) {
        if (recipeEntry == null) {
            return null;
        }
        try {
            Method value = recipeEntry.getClass().getMethod("value");
            return value.invoke(recipeEntry);
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.trace("Reflection probe for recipe value() failed", exception);
            return recipeEntry;
        }
    }

    private static ItemStack extractRecipeOutput(Object recipe, CompanionEntity companion, RecipeManager recipeManager) {
        for (Method method : recipe.getClass().getMethods()) {
            if (!method.getName().equals("getResult") || !ItemStack.class.isAssignableFrom(method.getReturnType())) {
                continue;
            }
            try {
                if (method.getParameterCount() == 0) {
                    return (ItemStack) method.invoke(recipe);
                }
                if (method.getParameterCount() == 1) {
                    Object argument = resolveRecipeArgument(method.getParameterTypes()[0], companion, recipeManager);
                    if (argument != null) {
                        return (ItemStack) method.invoke(recipe, argument);
                    }
                }
            } catch (Exception exception) {
                AiCompanionMod.LOGGER.trace("Reflection probe for getResult() failed: {}", method, exception);
            }
        }
        return ItemStack.EMPTY;
    }

    private static Object resolveRecipeArgument(Class<?> parameterType, CompanionEntity companion, RecipeManager recipeManager) {
        if (parameterType.isInstance(recipeManager)) {
            return recipeManager;
        }
        try {
            Method worldRegistryManager = companion.getWorld().getClass().getMethod("getRegistryManager");
            Object registryManager = worldRegistryManager.invoke(companion.getWorld());
            if (parameterType.isInstance(registryManager)) {
                return registryManager;
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.trace("Reflection probe for world getRegistryManager() failed", exception);
        }
        try {
            Object server = companion.getWorld().getServer();
            if (server != null) {
                Method serverRegistryManager = server.getClass().getMethod("getRegistryManager");
                Object registryManager = serverRegistryManager.invoke(server);
                if (parameterType.isInstance(registryManager)) {
                    return registryManager;
                }
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.trace("Reflection probe for server getRegistryManager() failed", exception);
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<Ingredient> extractIngredients(Object recipe) {
        try {
            Method method = recipe.getClass().getMethod("getIngredients");
            Object result = method.invoke(recipe);
            if (result instanceof List<?> list) {
                List<Ingredient> ingredients = new ArrayList<>();
                for (Object value : list) {
                    if (value instanceof Ingredient ingredient && !ingredient.isEmpty()) {
                        ingredients.add(ingredient);
                    }
                }
                return ingredients;
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.trace("Reflection probe for getIngredients() failed", exception);
        }
        return List.of();
    }

    private static Map<Item, Integer> resolveRequiredItems(List<Ingredient> ingredients, int craftOperations) {
        Map<Item, Integer> required = new LinkedHashMap<>();
        for (Ingredient ingredient : ingredients) {
            Optional<Item> item = firstMatchingItem(ingredient);
            if (item.isEmpty()) {
                return Map.of();
            }
            required.merge(item.get(), craftOperations, Integer::sum);
        }
        return required;
    }

    private static Optional<Item> firstMatchingItem(Ingredient ingredient) {
        for (String methodName : List.of("getMatchingStacks", "getMatchingItems")) {
            try {
                Object result = ingredient.getClass().getMethod(methodName).invoke(ingredient);
                Optional<Item> item = firstMatchingItemFromResult(result);
                if (item.isPresent()) {
                    return item;
                }
            } catch (Exception exception) {
                AiCompanionMod.LOGGER.trace("Reflection probe for {} failed", methodName, exception);
            }
        }
        return Optional.empty();
    }

    private static Optional<Item> firstMatchingItemFromResult(Object result) {
        if (result == null) {
            return Optional.empty();
        }
        if (result instanceof ItemStack[] stacks) {
            for (ItemStack stack : stacks) {
                if (!stack.isEmpty()) {
                    return Optional.of(stack.getItem());
                }
            }
            return Optional.empty();
        }
        if (result instanceof Stream<?> stream) {
            return stream.map(CraftItemTool::itemFromUnknownCandidate)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst();
        }
        if (result instanceof Collection<?> collection) {
            for (Object value : collection) {
                Optional<Item> item = itemFromUnknownCandidate(value);
                if (item.isPresent()) {
                    return item;
                }
            }
            return Optional.empty();
        }
        if (result.getClass().isArray()) {
            int length = Array.getLength(result);
            for (int i = 0; i < length; i++) {
                Optional<Item> item = itemFromUnknownCandidate(Array.get(result, i));
                if (item.isPresent()) {
                    return item;
                }
            }
        }
        return itemFromUnknownCandidate(result);
    }

    private static Optional<Item> itemFromUnknownCandidate(Object candidate) {
        if (candidate instanceof ItemStack stack && !stack.isEmpty()) {
            return Optional.of(stack.getItem());
        }
        if (candidate instanceof Item item) {
            return Optional.of(item);
        }
        if (candidate == null) {
            return Optional.empty();
        }
        try {
            Method valueMethod = candidate.getClass().getMethod("value");
            Object value = valueMethod.invoke(candidate);
            if (value instanceof Item item) {
                return Optional.of(item);
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.trace("Reflection probe for value() on candidate failed", exception);
        }
        return Optional.empty();
    }

    private static String itemId(Item item) {
        return Registries.ITEM.getId(item).toString();
    }

    private record RecipeMatch(ItemStack output, List<Ingredient> ingredients) {}
}
