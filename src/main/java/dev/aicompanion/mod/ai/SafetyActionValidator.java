package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Set;

/**
 * Validates companion actions before execution.
 * Prevents breaking important blocks, attacking friendly mobs,
 * and wasting rare items.
 */
public final class SafetyActionValidator {

    private static final Set<Block> PROTECTED_BLOCKS = Set.of(
        Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.ENDER_CHEST,
        Blocks.SHULKER_BOX, Blocks.BEACON, Blocks.ENCHANTING_TABLE,
        Blocks.ANVIL, Blocks.BREWING_STAND, Blocks.FURNACE,
        Blocks.BLAST_FURNACE, Blocks.SMOKER, Blocks.CRAFTING_TABLE,
        Blocks.RESPAWN_ANCHOR, Blocks.WHITE_BED
    );

    private static final Set<Item> RARE_ITEMS = Set.of(
        Items.DIAMOND, Items.EMERALD, Items.NETHERITE_INGOT,
        Items.NETHER_STAR, Items.ELYTRA, Items.TOTEM_OF_UNDYING,
        Items.ENCHANTED_GOLDEN_APPLE, Items.DRAGON_EGG,
        Items.HEART_OF_THE_SEA, Items.TRIDENT
    );

    private int blockedActions;

    /**
     * Check if a block break action is safe.
     *
     * @return 0 if safe, 1 if protected block, 2 if world is null
     */
    public int validateBlockBreak(World world, BlockPos pos) {
        if (world == null || pos == null) {
            return 2;
        }
        try {
            Block block = world.getBlockState(pos).getBlock();
            if (PROTECTED_BLOCKS.contains(block)) {
                this.blockedActions++;
                AiCompanionMod.LOGGER.debug("SafetyActionValidator: blocked break of protected block {} at {}",
                    block, pos);
                return 1;
            }
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyActionValidator: block break validation failed", e);
            return 2;
        }
    }

    /**
     * Check if attacking a target is safe.
     *
     * @return 0 if safe, 1 if friendly mob, 2 if null
     */
    public int validateAttack(LivingEntity target) {
        if (target == null) {
            return 2;
        }
        try {
            if (target instanceof VillagerEntity) {
                this.blockedActions++;
                return 1;
            }
            if (target instanceof IronGolemEntity) {
                this.blockedActions++;
                return 1;
            }
            if (target instanceof AnimalEntity animal && animal.isBaby()) {
                this.blockedActions++;
                return 1;
            }
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyActionValidator: attack validation failed", e);
            return 2;
        }
    }

    /**
     * Check if using/discarding an item is safe.
     *
     * @return 0 if safe, 1 if rare item, 2 if null
     */
    public int validateItemUse(Item item) {
        if (item == null) {
            return 2;
        }
        try {
            if (RARE_ITEMS.contains(item)) {
                this.blockedActions++;
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return 2;
        }
    }

    /**
     * Check if an item should not be thrown away.
     */
    public boolean isItemProtected(Item item) {
        return item != null && RARE_ITEMS.contains(item);
    }

    /**
     * Check if a block is in the protected set.
     */
    public boolean isBlockProtected(Block block) {
        return block != null && PROTECTED_BLOCKS.contains(block);
    }

    public int blockedActionCount() {
        return this.blockedActions;
    }
}
