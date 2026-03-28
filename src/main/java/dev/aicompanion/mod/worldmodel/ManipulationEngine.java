package dev.aicompanion.mod.worldmodel;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralized manipulation engine for tool selection, block placement,
 * block breaking, entity interaction, and inventory reservation.
 * <p>
 * Skills call ManipulationEngine as a helper instead of reimplementing
 * these common operations. This avoids code duplication across
 * MineBlockSkill, DigAreaSkill, PlaceBlockSkill, BuildStructureSkill,
 * StoreSkill, TakeSkill, etc.
 */
public final class ManipulationEngine {

    // ── Tool break prevention ───────────────────────────────────────────────
    private static final double TOOL_STOP_THRESHOLD = 0.10D;
    private static final int TOOL_MIN_DURABILITY_RESERVE = 10;

    // ── Reservation tracking (in-memory) ────────────────────────────────────
    private final Map<String, Integer> reservations = new ConcurrentHashMap<>();

    // ═════════════════════════════════════════════════════════════════════════
    // Tool Selection
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Selects the best tool from the companion's inventory for the given block.
     * Uses TagResolver for tag-based detection, then picks the highest mining speed.
     *
     * @return the best tool ItemStack, or ItemStack.EMPTY if no suitable tool found
     */
    public ItemStack selectBestTool(CompanionEntity companion, BlockState target) {
        if (target == null || target.isAir()) return ItemStack.EMPTY;

        // Check if current hand tool is already suitable
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (!mainHand.isEmpty() && mainHand.isSuitableFor(target)) {
            if (!isToolAboutToBreak(mainHand)) {
                return mainHand;
            }
        }

        // Use TagResolver to determine required tool class
        Class<? extends MiningToolItem> requiredClass =
            dev.aicompanion.mod.data.TagResolver.requiredToolClass(target);

        var inventory = companion.getCompanionInventory();
        if (inventory == null) return ItemStack.EMPTY;

        int bestSlot = -1;
        float bestSpeed = mainHand.isEmpty() ? 1.0f : mainHand.getMiningSpeedMultiplier(target);

        // First pass: tools of the required class
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            if (!(stack.getItem() instanceof MiningToolItem)) continue;
            if (isToolAboutToBreak(stack)) continue;
            if (requiredClass != null && !requiredClass.isInstance(stack.getItem())) continue;
            float speed = stack.getMiningSpeedMultiplier(target);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = slot;
            }
        }

        // Second pass: any mining tool if no class-specific tool found
        if (bestSlot < 0 && requiredClass != null) {
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (stack.isEmpty()) continue;
                if (!(stack.getItem() instanceof MiningToolItem)) continue;
                if (isToolAboutToBreak(stack)) continue;
                float speed = stack.getMiningSpeedMultiplier(target);
                if (speed > bestSpeed) {
                    bestSpeed = speed;
                    bestSlot = slot;
                }
            }
        }

        if (bestSlot < 0) return ItemStack.EMPTY;
        return inventory.getStack(bestSlot).copy();
    }

    /**
     * Equips the given tool into the companion's main hand.
     * Stashes the current hand item back to inventory.
     */
    public void equipTool(CompanionEntity companion, ItemStack tool) {
        if (tool == null || tool.isEmpty()) return;

        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);

        // Find the tool in inventory to remove it from there
        var inventory = companion.getCompanionInventory();
        if (inventory != null) {
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (ItemStack.areEqual(stack, tool)) {
                    inventory.setStack(slot, ItemStack.EMPTY);
                    break;
                }
            }
        }

        // Stash current hand item
        if (!mainHand.isEmpty()) {
            var inv = companion.getInventoryController();
            if (inv != null) inv.returnStack(mainHand.copy());
        }

        companion.equipStack(EquipmentSlot.MAINHAND, tool);
    }

    /**
     * Convenience: selects and equips the best tool for the target block.
     * Returns true if a tool was equipped or hand is already suitable.
     */
    public boolean autoEquipBestTool(CompanionEntity companion, BlockState target) {
        if (target == null || target.isAir()) return true;

        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (!mainHand.isEmpty() && mainHand.isSuitableFor(target) && !isToolAboutToBreak(mainHand)) {
            return true;
        }

        ItemStack best = selectBestTool(companion, target);
        if (best.isEmpty()) return false;

        equipTool(companion, best);
        return true;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Placement
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Checks if a block can be placed at the given position.
     * The target position must be air or liquid, and must have at least one solid neighbor.
     */
    public boolean canPlaceAt(ServerWorld world, BlockPos pos, BlockState toPlace) {
        if (world == null || pos == null) return false;
        BlockState current = world.getBlockState(pos);
        if (!current.isAir() && !current.isLiquid() && !current.isReplaceable()) return false;
        // Must have at least one solid adjacent block for placement support
        for (Direction dir : Direction.values()) {
            BlockState neighbor = world.getBlockState(pos.offset(dir));
            if (neighbor.isSolidBlock(world, pos.offset(dir))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Finds a position adjacent to the target where the companion can stand
     * without standing ON the target itself.
     */
    public BlockPos findPlacementAnchor(ServerWorld world, BlockPos target, CompanionEntity companion) {
        if (world == null || target == null) return target;
        BlockPos[] candidates = {
            target.north(), target.south(), target.east(), target.west()
        };
        for (BlockPos candidate : candidates) {
            BlockState feet = world.getBlockState(candidate);
            BlockState head = world.getBlockState(candidate.up());
            BlockState ground = world.getBlockState(candidate.down());
            if (!feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement()) {
                return candidate;
            }
        }
        // Fallback: try one block below target's neighbors
        for (BlockPos candidate : candidates) {
            BlockPos lower = candidate.down();
            BlockState feet = world.getBlockState(lower);
            BlockState head = world.getBlockState(lower.up());
            BlockState ground = world.getBlockState(lower.down());
            if (!feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement()) {
                return lower;
            }
        }
        return target.north(); // last resort
    }

    /**
     * Places a block at the given position. Consumes the block item from inventory.
     * Returns true if placement succeeded.
     */
    public boolean placeBlock(CompanionEntity companion, ServerWorld world, BlockPos pos, Block block) {
        if (world == null || pos == null || block == null) return false;

        BlockState current = world.getBlockState(pos);
        if (!current.isAir() && !current.isLiquid() && !current.isReplaceable()) return false;

        // Consume from inventory
        var inv = companion.getInventoryController();
        if (inv != null) {
            Item blockItem = block.asItem();
            if (blockItem != null && blockItem != net.minecraft.item.Items.AIR) {
                if (inv.getCount(blockItem) <= 0) return false;
                inv.consume(blockItem, 1);
            }
        }

        companion.swingHand(Hand.MAIN_HAND);
        companion.getLookControl().lookAt(
            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        world.setBlockState(pos, block.getDefaultState());
        return true;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Break
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Checks if a block can be broken (not air, not unbreakable).
     */
    public boolean canBreak(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) return false;
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) return false;
        float hardness = state.getHardness(world, pos);
        return hardness >= 0f; // negative = unbreakable (bedrock)
    }

    /**
     * Breaks a block, collects drops into companion inventory, and damages the held tool.
     * Returns true if the block was successfully broken.
     */
    public boolean breakBlock(CompanionEntity companion, ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) return false;
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) return false;

        List<ItemStack> drops = Block.getDroppedStacks(
            state, world, pos,
            world.getBlockEntity(pos),
            companion, companion.getMainHandStack());

        world.setBlockBreakingInfo(companion.getId(), pos, -1); // clear crack
        companion.swingHand(Hand.MAIN_HAND);
        world.breakBlock(pos, false, companion); // false = we handle drops

        // Collect drops
        var inv = companion.getInventoryController();
        if (inv != null) {
            for (ItemStack drop : drops) {
                inv.add(drop);
            }
        }

        // Tool durability
        ItemStack tool = companion.getMainHandStack();
        if (!tool.isEmpty() && tool.isDamageable()) {
            tool.damage(1, companion, EquipmentSlot.MAINHAND);
            if (tool.isEmpty()) {
                companion.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
        }

        return true;
    }

    /**
     * Verifies that a block at the given position has been broken (is now air).
     */
    public boolean verifyBroken(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) return false;
        return world.getBlockState(pos).isAir();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Interaction
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Simulates a right-click interaction on a block (e.g., open chest, use crafting table).
     * Swings hand and looks at the block. Returns true if the block entity is interactable.
     */
    public boolean interactWithBlock(CompanionEntity companion, ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) return false;
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) return false;

        companion.swingHand(Hand.MAIN_HAND);
        companion.getLookControl().lookAt(
            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

        // Check for inventory-bearing block entity (chest, barrel, furnace, etc.)
        var blockEntity = world.getBlockEntity(pos);
        return blockEntity instanceof Inventory;
    }

    /**
     * Simulates interaction with an entity (e.g., trade with villager, ride).
     * Looks at the entity and swings hand. Returns true if the entity is alive.
     */
    public boolean interactWithEntity(CompanionEntity companion, Entity target) {
        if (target == null || !target.isAlive()) return false;

        companion.getLookControl().lookAt(target, 30f, 30f);
        companion.swingHand(Hand.MAIN_HAND);
        return true;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Inventory Reservation
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * Reserves items in the inventory for a planned operation.
     * The reservation is logical only (does not move items).
     * Returns true if enough items are available after accounting for existing reservations.
     */
    public boolean reserveItems(InventoryController inv, String item, int count) {
        if (inv == null || item == null || item.isBlank() || count <= 0) return false;

        Item mcItem = Registries.ITEM.get(Identifier.of("minecraft", item));
        if (mcItem == null) return false;

        int available = inv.getCount(mcItem);
        int alreadyReserved = reservations.getOrDefault(item, 0);
        int effectiveAvailable = available - alreadyReserved;

        if (effectiveAvailable < count) return false;

        reservations.merge(item, count, Integer::sum);
        return true;
    }

    /**
     * Releases a previously made reservation (e.g., on skill cancel).
     */
    public void releaseReservation(InventoryController inv, String item, int count) {
        if (item == null || item.isBlank() || count <= 0) return;
        int current = reservations.getOrDefault(item, 0);
        int newCount = Math.max(0, current - count);
        if (newCount == 0) {
            reservations.remove(item);
        } else {
            reservations.put(item, newCount);
        }
    }

    /**
     * Consumes reserved items from inventory.
     * Reduces the reservation and actually removes items.
     * Returns true if consumption succeeded.
     */
    public boolean consumeReserved(InventoryController inv, String item, int count) {
        if (inv == null || item == null || item.isBlank() || count <= 0) return false;

        int reserved = reservations.getOrDefault(item, 0);
        if (reserved < count) return false;

        Item mcItem = Registries.ITEM.get(Identifier.of("minecraft", item));
        if (mcItem == null) return false;

        boolean consumed = inv.consume(mcItem, count);
        if (consumed) {
            releaseReservation(inv, item, count);
        }
        return consumed;
    }

    /**
     * Clears all reservations. Called on companion reset or death.
     */
    public void clearAllReservations() {
        reservations.clear();
    }

    // ── Internal helpers ────────────────────────────────────────────────────

    private static boolean isToolAboutToBreak(ItemStack tool) {
        if (tool.isEmpty() || !tool.isDamageable()) return false;
        int remaining = tool.getMaxDamage() - tool.getDamage();
        int maxDur = Math.max(1, tool.getMaxDamage());
        return remaining <= TOOL_MIN_DURABILITY_RESERVE
            || (double) remaining / maxDur < TOOL_STOP_THRESHOLD;
    }
}
