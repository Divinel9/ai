package dev.aicompanion.mod.data;

import net.minecraft.block.BlockState;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.registry.tag.BlockTags;

/**
 * Tag-based tool selection using Minecraft's block tags.
 * <p>
 * Replaces hardcoded block-ID string matching with the game's own tag system:
 * {@code BlockTags.PICKAXE_MINEABLE}, {@code BlockTags.AXE_MINEABLE},
 * {@code BlockTags.SHOVEL_MINEABLE}, {@code BlockTags.HOE_MINEABLE}.
 */
public final class TagResolver {

    private TagResolver() {}

    /**
     * Returns the best base tool item for mining the given block state.
     * Uses Minecraft's block tags to determine the correct tool type.
     * Returns {@code null} if no specific tool is required (e.g. dirt by hand).
     */
    public static Item bestToolFor(BlockState state) {
        if (state == null || state.isAir()) return null;

        if (state.isIn(BlockTags.PICKAXE_MINEABLE)) {
            return Items.WOODEN_PICKAXE; // base pickaxe — caller should pick best tier
        }
        if (state.isIn(BlockTags.AXE_MINEABLE)) {
            return Items.WOODEN_AXE;
        }
        if (state.isIn(BlockTags.SHOVEL_MINEABLE)) {
            return Items.WOODEN_SHOVEL;
        }
        if (state.isIn(BlockTags.HOE_MINEABLE)) {
            return Items.WOODEN_HOE;
        }

        return null; // no specific tool needed
    }

    /**
     * Returns the MiningToolItem subclass required for the given block state.
     * This is useful for inventory scanning where we need to find tools by type.
     */
    public static Class<? extends MiningToolItem> requiredToolClass(BlockState state) {
        if (state == null || state.isAir()) return null;

        if (state.isIn(BlockTags.PICKAXE_MINEABLE)) return PickaxeItem.class;
        if (state.isIn(BlockTags.AXE_MINEABLE)) return AxeItem.class;
        if (state.isIn(BlockTags.SHOVEL_MINEABLE)) return ShovelItem.class;
        if (state.isIn(BlockTags.HOE_MINEABLE)) return HoeItem.class;

        // If block requires a tool but isn't in any mineable tag, default to pickaxe
        if (state.isToolRequired()) return PickaxeItem.class;

        return null;
    }

    /**
     * Check if the given tool is suitable for mining the block.
     * Uses block tags rather than item.isSuitableFor() for a more authoritative check.
     */
    public static boolean isMineable(BlockState state, Item tool) {
        if (state == null || state.isAir()) return false;
        if (tool == null) {
            // No tool = hand mining. Only works if block doesn't require a tool.
            return !requiresSpecificTool(state);
        }

        if (tool instanceof PickaxeItem && state.isIn(BlockTags.PICKAXE_MINEABLE)) return true;
        if (tool instanceof AxeItem && state.isIn(BlockTags.AXE_MINEABLE)) return true;
        if (tool instanceof ShovelItem && state.isIn(BlockTags.SHOVEL_MINEABLE)) return true;
        if (tool instanceof HoeItem && state.isIn(BlockTags.HOE_MINEABLE)) return true;

        return false;
    }

    /**
     * Check if the block requires a specific tool to drop items (e.g. stone needs pickaxe).
     */
    public static boolean requiresSpecificTool(BlockState state) {
        if (state == null) return false;
        return state.isToolRequired();
    }

    /**
     * Check if the block requires at least a stone-tier tool.
     */
    public static boolean needsStoneTool(BlockState state) {
        if (state == null) return false;
        return state.isIn(BlockTags.NEEDS_STONE_TOOL);
    }

    /**
     * Check if the block requires at least an iron-tier tool.
     */
    public static boolean needsIronTool(BlockState state) {
        if (state == null) return false;
        return state.isIn(BlockTags.NEEDS_IRON_TOOL);
    }

    /**
     * Check if the block requires at least a diamond-tier tool.
     */
    public static boolean needsDiamondTool(BlockState state) {
        if (state == null) return false;
        return state.isIn(BlockTags.NEEDS_DIAMOND_TOOL);
    }

    /**
     * Get the minimum tool tier name required for the block.
     * Returns "none", "wood", "stone", "iron", or "diamond".
     */
    public static String minimumTierName(BlockState state) {
        if (state == null) return "none";
        if (state.isIn(BlockTags.NEEDS_DIAMOND_TOOL)) return "diamond";
        if (state.isIn(BlockTags.NEEDS_IRON_TOOL)) return "iron";
        if (state.isIn(BlockTags.NEEDS_STONE_TOOL)) return "stone";
        if (state.isToolRequired()) return "wood";
        return "none";
    }
}
