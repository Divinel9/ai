package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

import java.util.Map;
import java.util.Set;

/**
 * Prevents companion from wasting resources.
 * Guards against using diamond tools on dirt, throwing away rare items,
 * and eating golden apples at full health.
 */
public final class SafetyResourceGuard {

    private static final Set<Item> DIAMOND_TOOLS = Set.of(
        Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL,
        Items.DIAMOND_HOE, Items.DIAMOND_SWORD
    );

    private static final Set<Item> NETHERITE_TOOLS = Set.of(
        Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL,
        Items.NETHERITE_HOE, Items.NETHERITE_SWORD
    );

    private static final Set<Block> SOFT_BLOCKS = Set.of(
        Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.GRAVEL,
        Blocks.CLAY, Blocks.SOUL_SAND, Blocks.SOUL_SOIL
    );

    private static final Set<Item> PRECIOUS_FOOD = Set.of(
        Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
        Items.GOLDEN_CARROT
    );

    private static final Set<Item> UNDISCARDABLE_ITEMS = Set.of(
        Items.NETHER_STAR, Items.ELYTRA, Items.TOTEM_OF_UNDYING,
        Items.DRAGON_EGG, Items.BEACON, Items.ENCHANTED_GOLDEN_APPLE,
        Items.HEART_OF_THE_SEA, Items.TRIDENT
    );

    private int wastePreventedCount;

    /**
     * Check if using a specific tool on a block is wasteful.
     *
     * @return 0 if OK, 1 if wasteful (high-tier tool on soft block)
     */
    public int validateToolUse(Item tool, Block targetBlock) {
        if (tool == null || targetBlock == null) {
            return 0;
        }
        try {
            boolean isHighTier = DIAMOND_TOOLS.contains(tool) || NETHERITE_TOOLS.contains(tool);
            if (isHighTier && SOFT_BLOCKS.contains(targetBlock)) {
                this.wastePreventedCount++;
                AiCompanionMod.LOGGER.debug("SafetyResourceGuard: prevented using {} on soft block {}",
                    tool, targetBlock);
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Check if eating a food item is wasteful (e.g., golden apple at full health).
     *
     * @return 0 if OK, 1 if wasteful
     */
    public int validateFoodUse(Item food, float currentHealth, float maxHealth) {
        if (food == null) {
            return 0;
        }
        try {
            if (PRECIOUS_FOOD.contains(food) && currentHealth >= maxHealth - 2.0F) {
                this.wastePreventedCount++;
                AiCompanionMod.LOGGER.debug("SafetyResourceGuard: prevented eating {} at near-full health", food);
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Check if an item should never be discarded.
     *
     * @return 0 if OK to discard, 1 if protected
     */
    public int validateDiscard(Item item) {
        if (item == null) {
            return 0;
        }
        try {
            if (UNDISCARDABLE_ITEMS.contains(item)) {
                this.wastePreventedCount++;
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Check if a tool is high-tier.
     */
    public boolean isHighTierTool(Item tool) {
        return DIAMOND_TOOLS.contains(tool) || NETHERITE_TOOLS.contains(tool);
    }

    /**
     * Check if food is precious.
     */
    public boolean isPreciousFood(Item food) {
        return PRECIOUS_FOOD.contains(food);
    }

    public int wastePreventedCount() {
        return this.wastePreventedCount;
    }
}
