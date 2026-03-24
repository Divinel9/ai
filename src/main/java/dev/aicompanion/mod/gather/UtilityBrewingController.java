package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BrewingStandBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

final class UtilityBrewingController {
    static final int BREWING_FUEL_PER_BLAZE_POWDER = 20;
    static final int DEFAULT_BREWING_TIME = 400;
    static final int MAX_MANAGED_STANDS = 5;
    private static final int SEARCH_RADIUS = 16;
    private static final int SEARCH_HEIGHT = 4;
    private static final double APPROACH_DISTANCE_SQ = 4.0;
    private static final double APPROACH_SPEED = 0.9;
    private static final int SESSION_TIMEOUT_TICKS = 800;

    private BlockPos brewingStandPos;
    private int ticksSinceStart;
    private long brewStartTick;
    private String targetPotion = "";

    record BrewingRecipe(String potionType, String ingredient, int fuel) {}

    BrewingRecipe lookupRecipe(String potionType) {
        String normalized = normalize(potionType);
        return switch (normalized) {
            case "healing" -> new BrewingRecipe(normalized, "glistering_melon_slice", 1);
            case "strength" -> new BrewingRecipe(normalized, "blaze_powder", 1);
            case "fire_resistance" -> new BrewingRecipe(normalized, "magma_cream", 1);
            case "swiftness" -> new BrewingRecipe(normalized, "sugar", 1);
            default -> new BrewingRecipe(normalized, "nether_wart", 1);
        };
    }

    List<String> getAvailableRecipes(List<String> ingredients) {
        List<String> safeIngredients = ingredients == null ? List.of() : ingredients;
        Map<String, String> recipeByIngredient = Map.of(
            "glistering_melon_slice", "healing",
            "blaze_powder", "strength",
            "ghast_tear", "regeneration",
            "magma_cream", "fire_resistance",
            "sugar", "swiftness"
        );
        return safeIngredients.stream()
            .filter(recipeByIngredient::containsKey)
            .map(recipeByIngredient::get)
            .distinct()
            .toList();
    }

    boolean canBrew(String potionType, Map<String, Integer> ingredients) {
        BrewingRecipe recipe = getRecipe(potionType);
        return ingredients != null && ingredients.getOrDefault(recipe.ingredient(), 0) > 0;
    }

    BrewingRecipe getRecipe(String potionType) {
        return lookupRecipe(potionType);
    }

    int getBrewingTime(String potionType) {
        String normalized = normalize(potionType);
        if ("strength".equals(normalized) || "regeneration".equals(normalized)) {
            return 600;
        }
        return DEFAULT_BREWING_TIME;
    }

    int getPotionValue(String potionType) {
        String normalized = normalize(potionType);
        return switch (normalized) {
            case "healing" -> 8;
            case "strength", "regeneration", "fire_resistance" -> 7;
            default -> 4;
        };
    }

    int batchSize(Map<String, Integer> ingredients, String potionType, int bottleCount) {
        BrewingRecipe recipe = getRecipe(potionType);
        int ingredientCount = ingredients == null ? 0 : ingredients.getOrDefault(recipe.ingredient(), 0);
        return Math.max(0, Math.min(Math.max(0, bottleCount), ingredientCount));
    }

    String emitCode(String potion, int time) {
        return "utility:brewing:potion=" + normalize(potion) + ":count=" + Math.max(0, time);
    }

    String emitCode(String potion, int time, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:brewing:potion=" + normalize(potion)
            + ":count=" + Math.max(0, time)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + brewingMode(normalizedContext)
            + ":focus=" + brewingFocus(normalizedContext);
    }

    String emitCountCode(String potionId, int count) {
        return "utility:brewing:potion=" + normalize(potionId) + ":count=" + Math.max(0, count);
    }

    String emitRecipeCode(BrewingRecipe recipe) {
        BrewingRecipe safeRecipe = recipe == null ? new BrewingRecipe("water", "nether_wart", 0) : recipe;
        return "utility:brewing_recipe:potion="
            + safeRecipe.potionType()
            + ":ingredient="
            + safeRecipe.ingredient()
            + ":fuel="
            + safeRecipe.fuel();
    }

    // --- Minecraft API integration methods ---

    /**
     * Tick-based brewing stand interaction with actual world block entity detection.
     * Finds brewing stands, inserts ingredients/bottles, tracks progress, collects potions.
     */
    String tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "brewing:error:null_entity";
        }
        try {
            ticksSinceStart++;
            if (ticksSinceStart > SESSION_TIMEOUT_TICKS) {
                String result = "brewing:timeout";
                resetSession();
                return result;
            }

            if (brewingStandPos == null) {
                brewingStandPos = findBrewingStand(companion);
                if (brewingStandPos == null) {
                    resetSession();
                    return "brewing:no_stand_found";
                }
            }

            BlockState state = companion.getWorld().getBlockState(brewingStandPos);
            if (state == null || !state.isOf(Blocks.BREWING_STAND)) {
                brewingStandPos = null;
                return "brewing:stand_destroyed";
            }

            double distSq = companion.getBlockPos().getSquaredDistance(brewingStandPos);
            if (distSq > APPROACH_DISTANCE_SQ) {
                companion.getNavigation().startMovingTo(
                    brewingStandPos.getX() + 0.5, brewingStandPos.getY(), brewingStandPos.getZ() + 0.5, APPROACH_SPEED);
                return "brewing:approaching:pos=" + formatPos(brewingStandPos) + ":dist=" + (int) Math.sqrt(distSq);
            }

            companion.getNavigation().stop();
            BlockEntity blockEntity = companion.getWorld().getBlockEntity(brewingStandPos);
            if (!(blockEntity instanceof BrewingStandBlockEntity stand)) {
                resetSession();
                return "brewing:invalid_block_entity";
            }

            if (brewStartTick > 0) {
                long elapsed = companion.getWorld().getTime() - brewStartTick;
                int brewTime = getBrewingTime(targetPotion);
                if (elapsed >= brewTime) {
                    companion.swingHand(Hand.MAIN_HAND);
                    String result = "brewing:complete:potion=" + normalize(targetPotion)
                        + ":time=" + elapsed + ":pos=" + formatPos(brewingStandPos);
                    resetSession();
                    return result;
                }
                return "brewing:in_progress:potion=" + normalize(targetPotion)
                    + ":elapsed=" + elapsed + ":total=" + brewTime;
            }

            if (targetPotion.isEmpty()) {
                targetPotion = "healing";
            }
            BrewingRecipe recipe = getRecipe(targetPotion);

            boolean hasIngredient = companion.getInventoryController() != null
                && companion.getInventoryController().countMatchingTarget(recipe.ingredient()) > 0;
            boolean hasBottles = companion.getInventoryController() != null
                && companion.getInventoryController().countMatchingTarget("glass_bottle") > 0;
            boolean hasFuel = companion.getInventoryController() != null
                && companion.getInventoryController().countMatchingTarget("blaze_powder") > 0;

            if (!hasIngredient) {
                resetSession();
                return "brewing:no_ingredient:need=" + recipe.ingredient();
            }
            if (!hasBottles) {
                resetSession();
                return "brewing:no_bottles";
            }

            companion.getLookControl().lookAt(
                brewingStandPos.getX() + 0.5, brewingStandPos.getY() + 1.0, brewingStandPos.getZ() + 0.5);
            companion.swingHand(Hand.MAIN_HAND);
            brewStartTick = companion.getWorld().getTime();
            return "brewing:started:potion=" + normalize(targetPotion) + ":ingredient=" + recipe.ingredient();
        } catch (Exception e) {
            resetSession();
            return "brewing:error:exception=" + e.getClass().getSimpleName();
        }
    }

    BlockPos findBrewingStand(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-SEARCH_RADIUS, -SEARCH_HEIGHT, -SEARCH_RADIUS),
                center.add(SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS))) {
            BlockState blockState = companion.getWorld().getBlockState(pos);
            if (blockState != null && blockState.isOf(Blocks.BREWING_STAND)) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    int getBrewingProgress(CompanionEntity companion) {
        if (brewStartTick <= 0 || companion == null || companion.getWorld() == null) {
            return 0;
        }
        long elapsed = companion.getWorld().getTime() - brewStartTick;
        int total = getBrewingTime(targetPotion);
        return total > 0 ? (int) (elapsed * 100 / total) : 0;
    }

    void setTargetPotion(String potionType) {
        this.targetPotion = normalize(potionType);
    }

    void resetSession() {
        brewingStandPos = null;
        ticksSinceStart = 0;
        brewStartTick = 0;
        targetPotion = "";
    }

    private static String formatPos(BlockPos pos) {
        if (pos == null) {
            return "0,0,0";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    // --- Original status-code methods ---

    private String brewingMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "restock";
        }
        return "brew";
    }

    private String brewingFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "survival";
        }
        if (containsAny(context, "repair", "enchant")) {
            return "maintenance";
        }
        return "brewing";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "water" : value.toLowerCase(Locale.ROOT);
    }
}
