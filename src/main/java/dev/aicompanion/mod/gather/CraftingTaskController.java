package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

public final class CraftingTaskController {
    private final InventoryController inventoryController;

    public CraftingTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void tick(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.CRAFTING_ASSIST) {
            return;
        }

        String action = companion.getBehaviorSettings().getRequestedCraftAction();
        if ("smelt_or_cook".equals(action)) {
            tickSmeltOrCook(companion);
            return;
        }
        if ("craft_recipe".equals(action)) {
            tickCraftRecipe(companion);
            return;
        }
        clear(companion);
    }

    private void tickSmeltOrCook(CompanionEntity companion) {
        BlockPos furnacePos = findNearbyFurnace(companion);
        if (furnacePos == null) {
            fail(companion, "Wanted to smelt or cook, but no nearby furnace-like block was found", "craft:failed:no-furnace");
            companion.getMemorySystem().recordActionOutcome("workstation_furnace", false, companion.getWorld().getTime(), companion.getBlockPos(), "No nearby furnace-like workstation was available");
            companion.getMemorySystem().setActionCooldown("craft_smelt_or_cook", companion.getWorld().getTime() + 160L);
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(furnacePos.getX() + 0.5D, furnacePos.getY(), furnacePos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(furnacePos.getX() + 0.5D, furnacePos.getY(), furnacePos.getZ() + 0.5D, 1.0D);
            return;
        }

        BlockEntity blockEntity = companion.getWorld().getBlockEntity(furnacePos);
        if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
            fail(companion, "Reached a furnace-like block, but its runtime state was unavailable", "craft:failed:stale-furnace", furnacePos);
            clear(companion);
            return;
        }

        if (!furnace.getStack(0).isEmpty()) {
            fail(companion, "Nearby furnace already has an input item, so the companion left it unchanged", "craft:failed:furnace-busy", furnacePos);
            clear(companion);
            return;
        }

        ItemStack input = this.inventoryController.extractSmeltInput(companion.getBehaviorSettings().getRequestedCraftTarget());
        if (input.isEmpty()) {
            fail(companion, "Wanted to smelt or cook, but no matching carried input was available", "craft:failed:no-input");
            clear(companion);
            return;
        }

        boolean neededFuel = furnace.getStack(1).isEmpty();
        ItemStack fuel = neededFuel ? this.inventoryController.extractFuelItem() : ItemStack.EMPTY;
        if (neededFuel && fuel.isEmpty()) {
            this.inventoryController.returnStack(input);
            fail(companion, "Wanted to smelt or cook, but no carried fuel was available", "craft:failed:no-fuel");
            clear(companion);
            return;
        }

        insertIntoFurnace(furnace, input, fuel);
        boolean verified = verifyFurnaceQueuedState(
            furnace.getStack(0).isOf(input.getItem()),
            furnace.getStack(0).getCount(),
            !furnace.getStack(1).isEmpty(),
            neededFuel
        );
        if (!verified) {
            fail(companion, "Reached a nearby furnace, but the smelt input did not verify after insertion", "craft:failed:smelt-not-queued", furnacePos);
            clear(companion);
            return;
        }

        companion.getMemorySystem().rememberPointOfInterest("workstation", furnace.getCachedState().getBlock().getName().getString(), furnacePos, companion.getWorld().getTime());
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Queued smelt/cook input in nearby furnace: " + furnacePos.toShortString(),
            3,
            companion.getWorld().getTime(),
            furnacePos
        );
        companion.getMemorySystem().recordActionOutcome("workstation_furnace", true, companion.getWorld().getTime(), furnacePos, "Used nearby furnace-like workstation successfully");
        companion.getBehaviorSettings().setLastWorkCycleSummary("craft:queued-smelt");
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, "Queued smelt or cook input in nearby furnace at " + furnacePos.toShortString());
        AiCompanionMod.LOGGER.info(
            "Crafting result: queued smelt_or_cook at={}, target={}",
            furnacePos.toShortString(),
            blankToDash(companion.getBehaviorSettings().getRequestedCraftTarget())
        );
        clear(companion);
    }

    private void tickCraftRecipe(CompanionEntity companion) {
        BlockPos tablePos = findNearbyCraftingTable(companion);
        if (tablePos == null) {
            fail(companion, "Wanted to craft a recipe, but no nearby crafting table was found", "craft:failed:no-table");
            companion.getMemorySystem().recordActionOutcome("workstation_crafting", false, companion.getWorld().getTime(), companion.getBlockPos(), "No nearby crafting workstation was available");
            companion.getMemorySystem().setActionCooldown("craft_recipe", companion.getWorld().getTime() + 160L);
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(tablePos.getX() + 0.5D, tablePos.getY(), tablePos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(tablePos.getX() + 0.5D, tablePos.getY(), tablePos.getZ() + 0.5D, 1.0D);
            return;
        }

        String requestedTarget = companion.getBehaviorSettings().getRequestedCraftTarget();
        ItemStack crafted = this.inventoryController.craftRecipe(requestedTarget).orElse(ItemStack.EMPTY);
        if (crafted.isEmpty()) {
            fail(companion, "Wanted to craft a recipe, but no supported recipe or carried ingredients were available", "craft:failed:no-recipe-or-ingredients", tablePos);
            clear(companion);
            return;
        }

        String outputTarget = Registries.ITEM.getId(crafted.getItem()).getPath();
        int beforeCount = this.inventoryController.countMatchingTarget(outputTarget);
        this.inventoryController.add(crafted);
        int afterCount = this.inventoryController.countMatchingTarget(outputTarget);
        if (!verifyCraftedInventoryDelta(beforeCount, afterCount, crafted.getCount())) {
            fail(companion, "Reached a nearby crafting table, but the crafted output did not verify in carried storage", "craft:failed:output-not-verified", tablePos);
            clear(companion);
            return;
        }

        companion.getMemorySystem().rememberPointOfInterest("workstation", companion.getWorld().getBlockState(tablePos).getBlock().getName().getString(), tablePos, companion.getWorld().getTime());
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Crafted a nearby table recipe into carried storage: " + crafted.getItem().toString(),
            3,
            companion.getWorld().getTime(),
            tablePos
        );
        companion.getMemorySystem().recordActionOutcome("workstation_crafting", true, companion.getWorld().getTime(), tablePos, "Used nearby crafting workstation successfully");
        companion.getBehaviorSettings().setLastWorkCycleSummary("craft:crafted:" + outputTarget);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, "Crafted " + crafted.getCount() + "x " + crafted.getName().getString() + " at nearby crafting table");
        AiCompanionMod.LOGGER.info(
            "Crafting result: crafted recipe at={}, target={}, output={}",
            tablePos.toShortString(),
            blankToDash(requestedTarget),
            crafted.getCount() + "x" + crafted.getItem()
        );
        clear(companion);
    }

    private void insertIntoFurnace(Inventory furnace, ItemStack input, ItemStack fuel) {
        furnace.setStack(0, input);
        if (!fuel.isEmpty() && furnace.getStack(1).isEmpty()) {
            furnace.setStack(1, fuel);
        }
        furnace.markDirty();
    }

    private BlockPos findNearbyFurnace(CompanionEntity companion) {
        BlockPos remembered = findRememberedWorkstation(companion, true);
        if (remembered != null) {
            return remembered;
        }
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
            if (blockEntity instanceof AbstractFurnaceBlockEntity) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyCraftingTable(CompanionEntity companion) {
        BlockPos remembered = findRememberedWorkstation(companion, false);
        if (remembered != null) {
            return remembered;
        }
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.CRAFTING_TABLE)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedCraftAction("");
        companion.getBehaviorSettings().setRequestedCraftTarget("");
        companion.getBehaviorSettings().setCurrentDirective(postTaskDirective(companion));
    }

    static boolean verifyFurnaceQueuedState(boolean inputMatches, int inputCount, boolean fuelPresent, boolean fuelWasRequired) {
        return inputMatches && inputCount > 0 && (!fuelWasRequired || fuelPresent);
    }

    static boolean verifyCraftedInventoryDelta(int beforeCount, int afterCount, int expectedIncrease) {
        return expectedIncrease > 0 && afterCount - beforeCount >= expectedIncrease;
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private BlockPos findRememberedWorkstation(CompanionEntity companion, boolean furnaceLike) {
        return companion.getMemorySystem().findPointsOfInterest("workstation").stream()
            .map(PointOfInterestMemory::position)
            .filter(pos -> pos.isWithinDistance(companion.getBlockPos(), 12.0D))
            .filter(pos -> {
                BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
                if (furnaceLike) {
                    return blockEntity instanceof AbstractFurnaceBlockEntity;
                }
                return companion.getWorld().getBlockState(pos).isOf(Blocks.CRAFTING_TABLE);
            })
            .findFirst()
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    private CompanionDirective postTaskDirective(CompanionEntity companion) {
        return companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway());
    }

    private void fail(CompanionEntity companion, String summary, String workSummary) {
        fail(companion, summary, workSummary, companion.getBlockPos());
    }

    private void fail(CompanionEntity companion, String summary, String workSummary, BlockPos pos) {
        companion.getBehaviorSettings().setLastWorkCycleSummary(workSummary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary);
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, companion.getWorld().getTime(), pos);
        AiCompanionMod.LOGGER.info("Crafting result: {}", summary);
    }
}
