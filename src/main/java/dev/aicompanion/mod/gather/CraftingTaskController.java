package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CraftingTaskController {
    static final int SMELT_TICKS_PER_ITEM = 200;
    private static final int WORKSTATION_REACH_SQ = 6;

    private final InventoryController inventoryController;
    private final SmeltingBatchOptimizer smeltingBatchOptimizer = new SmeltingBatchOptimizer();
    private final AutoCookingController autoCookingController = new AutoCookingController();
    private String activeCraftTarget = "";
    private int requestedCraftCount;
    private int completedCraftCount;
    private BlockPos activeFurnacePos;
    private String activeSmeltTarget = "";
    private int requestedSmeltCount;
    private int completedSmeltCount;
    private boolean smeltProgressReported;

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
        if ("list_craftable".equals(action)) {
            tickListCraftable(companion);
            return;
        }
        clear(companion);
    }

    private void tickSmeltOrCook(CompanionEntity companion) {
        CraftRequest request = parseCraftRequest(companion.getBehaviorSettings().getRequestedCraftTarget());
        if (request.target().isBlank()) {
            fail(companion, "Wanted to smelt or cook, but no target was provided", "craft:failed:no-input");
            clear(companion);
            return;
        }

        BlockPos furnacePos = this.activeFurnacePos != null ? this.activeFurnacePos.toImmutable() : findNearbyFurnace(companion);
        if (furnacePos == null) {
            fail(companion, "Wanted to smelt or cook, but no nearby furnace-like block was found", "craft:failed:no-furnace");
            reportOwner(companion, "smelt.no_furnace", "화로가 안 보여.");
            companion.getMemorySystem().recordActionOutcome("workstation_furnace", false, companion.getWorld().getTime(), companion.getBlockPos(), "No nearby furnace-like workstation was available");
            companion.getMemorySystem().setActionCooldown("craft_smelt_or_cook", companion.getWorld().getTime() + 160L);
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(furnacePos.getX() + 0.5D, furnacePos.getY(), furnacePos.getZ() + 0.5D) > WORKSTATION_REACH_SQ) {
            companion.getNavigation().startMovingTo(furnacePos.getX() + 0.5D, furnacePos.getY(), furnacePos.getZ() + 0.5D, 1.0D);
            return;
        }

        BlockEntity blockEntity = companion.getWorld().getBlockEntity(furnacePos);
        if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
            fail(companion, "Reached a furnace-like block, but its runtime state was unavailable", "craft:failed:stale-furnace", furnacePos);
            clear(companion);
            return;
        }

        if (this.activeSmeltTarget.isBlank()) {
            this.activeSmeltTarget = request.target();
            this.activeFurnacePos = furnacePos.toImmutable();
            this.requestedSmeltCount = request.count() > 0 ? request.count() : Math.max(1, this.inventoryController.countMatchingTarget(request.target()));
            this.completedSmeltCount = 0;
            this.smeltProgressReported = false;
        }

        if (!furnace.getStack(2).isEmpty() && furnace.getStack(0).isEmpty()) {
            ItemStack output = furnace.getStack(2).copy();
            furnace.setStack(2, ItemStack.EMPTY);
            furnace.markDirty();
            companion.swingHand(Hand.MAIN_HAND);
            this.inventoryController.add(output);
            this.completedSmeltCount += output.getCount();
            String outputId = Registries.ITEM.getId(output.getItem()).getPath();
            companion.getMemorySystem().recordActionOutcome("workstation_furnace", true, companion.getWorld().getTime(), furnacePos, checkSmeltingDone(outputId, output.getCount() * (long) SMELT_TICKS_PER_ITEM, output.getCount()));
            companion.getBehaviorSettings().setLastWorkCycleSummary("smelt:collected:" + outputId + ":" + this.completedSmeltCount);
            if (this.completedSmeltCount >= Math.max(1, this.requestedSmeltCount)) {
                reportOwner(companion, "smelt_complete", "다 구워졌어.");
                clear(companion);
            }
            return;
        }

        if (!furnace.getStack(0).isEmpty()) {
            if (!this.smeltProgressReported) {
                reportOwner(companion, "smelt.in_progress", "굽고 있어.");
                this.smeltProgressReported = true;
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary("smelt:waiting:" + this.activeSmeltTarget + ":" + this.completedSmeltCount);
            return;
        }

        if (this.completedSmeltCount >= Math.max(1, this.requestedSmeltCount)) {
            reportOwner(companion, "smelt_complete", "다 구워졌어.");
            clear(companion);
            return;
        }

        ItemStack input = this.inventoryController.extractSmeltInput(this.activeSmeltTarget);
        if (input.isEmpty()) {
            if (this.completedSmeltCount > 0) {
                reportOwner(
                    companion,
                    "craft.partial_success",
                    "{item}은 {count}개만 끝냈어.",
                    Map.of("item", this.activeSmeltTarget, "count", Integer.toString(this.completedSmeltCount))
                );
            } else {
                fail(companion, "Wanted to smelt or cook, but no matching carried input was available", "craft:failed:no-input");
                reportOwner(companion, "smelt.missing_material", "제련할 재료가 없어.");
            }
            clear(companion);
            return;
        }

        boolean neededFuel = furnace.getStack(1).isEmpty();
        ItemStack fuel = neededFuel ? this.inventoryController.extractFuelItem() : ItemStack.EMPTY;
        if (neededFuel && fuel.isEmpty()) {
            this.inventoryController.returnStack(input);
            fail(companion, "Wanted to smelt or cook, but no carried fuel was available", "craft:failed:no-fuel", furnacePos);
            reportOwner(companion, this.completedSmeltCount > 0 ? "smelt.fuel_ran_out" : "smelt.no_fuel", this.completedSmeltCount > 0 ? "중간에 연료가 떨어졌어." : "연료가 없어.");
            clear(companion);
            return;
        }

        SmeltingPlan plan = planSmelting(Registries.ITEM.getId(input.getItem()).getPath(), input.getCount());
        SmeltingBatchOptimizer.SmeltingBatch batch = this.smeltingBatchOptimizer.optimizeBatch(
            Map.of(Registries.ITEM.getId(input.getItem()).getPath(), input.getCount()),
            neededFuel ? fuel.getCount() : 1
        );
        insertIntoFurnace(furnace, input, fuel);
        companion.swingHand(Hand.MAIN_HAND);
        if (!verifyFurnaceQueuedState(furnace.getStack(0).isOf(input.getItem()), furnace.getStack(0).getCount(), !furnace.getStack(1).isEmpty(), neededFuel)) {
            fail(companion, "Reached a nearby furnace, but the smelt input did not verify after insertion", "craft:failed:smelt-not-queued", furnacePos);
            clear(companion);
            return;
        }

        companion.getMemorySystem().rememberPointOfInterest("workstation", furnace.getCachedState().getBlock().getName().getString(), furnacePos, companion.getWorld().getTime());
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "Queued smelt/cook input in nearby furnace: " + formatPos(furnacePos), 3, companion.getWorld().getTime(), furnacePos);
        companion.getMemorySystem().record(MemoryEventType.EVALUATION, plan.statusCode(), 1, companion.getWorld().getTime(), furnacePos);
        if (!batch.statusCode().isBlank()) {
            companion.getMemorySystem().record(MemoryEventType.EVALUATION, batch.statusCode(), 1, companion.getWorld().getTime(), furnacePos);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("craft:queued-smelt:" + plan.estimatedTicks());
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, "Queued smelt or cook input in nearby furnace at " + formatPos(furnacePos));
        reportOwner(companion, this.smeltProgressReported ? "smelt.in_progress" : "smelt_start", this.smeltProgressReported ? "굽고 있어." : "굽기 시작할게.");
        this.smeltProgressReported = true;
        AiCompanionMod.LOGGER.info("Crafting result: queued smelt_or_cook at={}, target={}", formatPos(furnacePos), blankToDash(companion.getBehaviorSettings().getRequestedCraftTarget()));
    }

    private void tickCraftRecipe(CompanionEntity companion) {
        CraftRequest request = parseCraftRequest(companion.getBehaviorSettings().getRequestedCraftTarget());
        String requestedTarget = request.target();
        if (requestedTarget.isBlank()) {
            fail(companion, "Wanted to craft a recipe, but no target was provided", "craft:failed:no-recipe-or-ingredients");
            clear(companion);
            return;
        }
        if (request.count() > 0 && (!requestedTarget.equals(this.activeCraftTarget) || this.requestedCraftCount <= 0)) {
            this.activeCraftTarget = requestedTarget;
            this.requestedCraftCount = request.count();
            this.completedCraftCount = 0;
        } else if (request.count() <= 0 && !requestedTarget.equals(this.activeCraftTarget)) {
            this.activeCraftTarget = requestedTarget;
            this.requestedCraftCount = 0;
            this.completedCraftCount = 0;
        }

        BlockPos tablePos = null;
        if (requiresCraftingTable(requestedTarget)) {
            tablePos = findNearbyCraftingTable(companion);
            if (tablePos == null) {
                tablePos = ensureCraftingTable(companion);
            }
            if (tablePos == null) {
                fail(companion, "Wanted to craft a recipe, but no nearby crafting table was found", "craft:failed:no-table");
                reportOwner(companion, "craft.no_crafting_table", "작업대가 안 보여.");
                companion.getMemorySystem().recordActionOutcome("workstation_crafting", false, companion.getWorld().getTime(), companion.getBlockPos(), "No nearby crafting workstation was available");
                companion.getMemorySystem().setActionCooldown("craft_recipe", companion.getWorld().getTime() + 160L);
                clear(companion);
                return;
            }

            if (companion.squaredDistanceTo(tablePos.getX() + 0.5D, tablePos.getY(), tablePos.getZ() + 0.5D) > WORKSTATION_REACH_SQ) {
                companion.getNavigation().startMovingTo(tablePos.getX() + 0.5D, tablePos.getY(), tablePos.getZ() + 0.5D, 1.0D);
                return;
            }
        }

        ItemStack crafted = this.inventoryController.craftRecipe(requestedTarget).orElse(ItemStack.EMPTY);
        if (crafted.isEmpty()) {
            fail(companion, "Wanted to craft a recipe, but no supported recipe or carried ingredients were available", "craft:failed:no-recipe-or-ingredients", tablePos == null ? companion.getBlockPos() : tablePos);
            if (this.requestedCraftCount > 0 && this.completedCraftCount > 0) {
                reportOwner(
                    companion,
                    "craft.partial_success",
                    "{item}은 {count}개만 끝냈어.",
                    Map.of("item", this.activeCraftTarget, "count", Integer.toString(this.completedCraftCount))
                );
            } else {
                Map<String, Integer> missingMaterials = this.inventoryController.missingCraftMaterials(requestedTarget);
                String missing = formatMissingMaterials(missingMaterials);
                boolean unknownRecipe = missingMaterials.isEmpty() && !this.inventoryController.canCraftRecipe(requestedTarget);
                reportOwner(
                    companion,
                    unknownRecipe ? "craft.unknown_recipe" : "craft.missing_materials",
                    missing.isBlank() ? "재료가 모자라." : "재료가 모자라. {missing}이 더 필요해.",
                    missing.isBlank() ? Map.of() : Map.of("missing", missing)
                );
            }
            clear(companion);
            return;
        }

        String outputTarget = Registries.ITEM.getId(crafted.getItem()).getPath();
        int beforeCount = this.inventoryController.countMatchingTarget(outputTarget);
        companion.swingHand(Hand.MAIN_HAND);
        this.inventoryController.add(crafted);
        int afterCount = this.inventoryController.countMatchingTarget(outputTarget);
        if (!verifyCraftedInventoryDelta(beforeCount, afterCount, crafted.getCount())) {
            fail(companion, "Reached a nearby crafting table, but the crafted output did not verify in carried storage", "craft:failed:output-not-verified", tablePos == null ? companion.getBlockPos() : tablePos);
            clear(companion);
            return;
        }

        if (tablePos != null) {
            companion.getMemorySystem().rememberPointOfInterest("workstation", companion.getWorld().getBlockState(tablePos).getBlock().getName().getString(), tablePos, companion.getWorld().getTime());
        }
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, "Crafted recipe into carried storage: " + outputTarget, 3, companion.getWorld().getTime(), tablePos == null ? companion.getBlockPos() : tablePos);
        companion.getMemorySystem().recordActionOutcome("workstation_crafting", true, companion.getWorld().getTime(), tablePos == null ? companion.getBlockPos() : tablePos, "Used crafting flow successfully");
        companion.getBehaviorSettings().setLastWorkCycleSummary("craft:crafted:" + outputTarget);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, "Crafted " + crafted.getCount() + "x " + crafted.getName().getString());
        this.completedCraftCount += crafted.getCount();

        int remaining = Math.max(0, request.count() - crafted.getCount());
        if (request.count() > 0 && remaining > 0) {
            companion.getBehaviorSettings().setRequestedCraftTarget(encodeCraftRequest(request.target(), remaining));
            reportOwner(companion, "craft.success", "{item} 계속 만들고 있어.", Map.of("item", crafted.getName().getString()));
            return;
        }

        reportOwner(companion, "craft.success", "{item} 만들었어!", Map.of("item", crafted.getName().getString()));
        AiCompanionMod.LOGGER.info(
            "Crafting result: crafted recipe at={}, target={}, output={}",
            formatPos(tablePos == null ? companion.getBlockPos() : tablePos),
            blankToDash(requestedTarget),
            crafted.getCount() + "x" + crafted.getItem()
        );
        clear(companion);
    }

    private void tickListCraftable(CompanionEntity companion) {
        List<String> craftable = new java.util.ArrayList<>(this.inventoryController.listCraftableTargets());
        try {
            Map<String, Integer> inventorySnapshot = this.inventoryController.snapshotStoredItemCounts();
            List<AutoCookingController.CookingRecipe> cookable = this.autoCookingController.planCooking(inventorySnapshot);
            for (AutoCookingController.CookingRecipe recipe : cookable) {
                String label = recipe.output() + " (" + recipe.method() + ")";
                if (!craftable.contains(label)) {
                    craftable.add(label);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AutoCookingController list error: {}", e.getMessage());
        }
        if (craftable.isEmpty()) {
            reportOwner(companion, "craft.nothing_craftable", "지금 만들 수 있는 게 없어.");
            clear(companion);
            return;
        }
        String joined = String.join(", ", craftable);
        companion.getBehaviorSettings().setLastWorkCycleSummary("craft:available:" + joined);
        reportOwner(companion, "craft.available_list", "지금은 {items}를 만들 수 있어.", Map.of("items", joined));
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

    private BlockPos ensureCraftingTable(CompanionEntity companion) {
        if (!this.inventoryController.canCraftRecipe("crafting_table")) {
            reportOwner(companion, "craft.no_table_no_planks", "작업대도 없고 판자도 없어.");
            return null;
        }
        ItemStack craftedTable = this.inventoryController.craftRecipe("crafting_table").orElse(ItemStack.EMPTY);
        if (craftedTable.isEmpty()) {
            return null;
        }
        BlockPos placement = companion.getBlockPos().offset(companion.getHorizontalFacing());
        if (!companion.getWorld().getBlockState(placement).isReplaceable()) {
            placement = companion.getBlockPos().up();
        }
        if (!companion.getWorld().getBlockState(placement).isReplaceable()) {
            this.inventoryController.returnStack(craftedTable);
            return null;
        }
        companion.getWorld().setBlockState(placement, Blocks.CRAFTING_TABLE.getDefaultState());
        companion.swingHand(Hand.MAIN_HAND);
        companion.getMemorySystem().rememberPointOfInterest("workstation", "crafting_table", placement, companion.getWorld().getTime());
        reportOwner(companion, "craft.made_table", "작업대 만들었어.");
        return placement.toImmutable();
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedCraftAction("");
        companion.getBehaviorSettings().setRequestedCraftTarget("");
        this.activeCraftTarget = "";
        this.requestedCraftCount = 0;
        this.completedCraftCount = 0;
        this.activeFurnacePos = null;
        this.activeSmeltTarget = "";
        this.requestedSmeltCount = 0;
        this.completedSmeltCount = 0;
        this.smeltProgressReported = false;
        companion.getBehaviorSettings().setCurrentDirective(postTaskDirective(companion));
    }

    static boolean verifyFurnaceQueuedState(boolean inputMatches, int inputCount, boolean fuelPresent, boolean fuelWasRequired) {
        return inputMatches && inputCount > 0 && (!fuelWasRequired || fuelPresent);
    }

    static boolean verifyCraftedInventoryDelta(int beforeCount, int afterCount, int expectedIncrease) {
        return expectedIncrease > 0 && afterCount - beforeCount >= expectedIncrease;
    }

    static SmeltingPlan planSmelting(String oreId, int count) {
        int safeCount = Math.max(0, count);
        String normalized = oreId == null ? "" : oreId;
        String outputId = switch (normalized) {
            case "iron_ore", "deepslate_iron_ore", "raw_iron" -> "iron_ingot";
            case "gold_ore", "deepslate_gold_ore", "raw_gold" -> "gold_ingot";
            case "copper_ore", "deepslate_copper_ore", "raw_copper" -> "copper_ingot";
            case "sand", "red_sand" -> "glass";
            case "raw_beef" -> "cooked_beef";
            case "raw_porkchop" -> "cooked_porkchop";
            case "raw_chicken" -> "cooked_chicken";
            case "raw_mutton" -> "cooked_mutton";
            case "raw_rabbit" -> "cooked_rabbit";
            default -> normalized;
        };
        long estimatedTicks = (long) safeCount * SMELT_TICKS_PER_ITEM;
        return new SmeltingPlan(normalized, outputId, safeCount, estimatedTicks, "smelt:plan:item=" + outputId + ":count=" + safeCount + ":ticks=" + estimatedTicks);
    }

    static String checkSmeltingDone(String itemId, long elapsedTicks, int itemCount) {
        int safeCount = Math.max(0, itemCount);
        if (safeCount <= 0 || elapsedTicks < (long) safeCount * SMELT_TICKS_PER_ITEM) {
            return "";
        }
        String normalized = itemId == null || itemId.isBlank() ? "item" : itemId;
        return "smelt:done:" + normalized + ":" + safeCount;
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String formatPos(BlockPos pos) {
        if (pos == null) {
            return "0,0,0";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String formatMissingMaterials(Map<String, Integer> missing) {
        if (missing == null || missing.isEmpty()) {
            return "";
        }
        return missing.entrySet().stream()
            .map(entry -> entry.getKey() + " x" + entry.getValue())
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    private boolean requiresCraftingTable(String target) {
        String normalized = target == null ? "" : target.toLowerCase(Locale.ROOT);
        return !"stick".equals(normalized)
            && !"torch".equals(normalized)
            && !"planks".equals(normalized)
            && !"diamond_sword".equals(normalized);
    }

    private CraftRequest parseCraftRequest(String value) {
        if (value == null || value.isBlank()) {
            return new CraftRequest("", 0);
        }
        int marker = value.lastIndexOf('#');
        if (marker < 0) {
            return new CraftRequest(value, 0);
        }
        try {
            return new CraftRequest(value.substring(0, marker), Integer.parseInt(value.substring(marker + 1)));
        } catch (NumberFormatException ignored) {
            return new CraftRequest(value, 0);
        }
    }

    private String encodeCraftRequest(String target, int count) {
        return count > 0 ? target + "#" + count : target;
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

    private void reportOwner(CompanionEntity companion, String key, String fallback) {
        reportOwner(companion, key, fallback, Map.of());
    }

    private void reportOwner(CompanionEntity companion, String key, String fallback, Map<String, String> replacements) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || !companion.getDialogueThrottle().trySpeak(companion.getWorld().getTime(), companion.getTarget() != null)) {
            return;
        }
        String resolved = ResponseTemplateLoader.get(key, fallback);
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            resolved = resolved.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + resolved), false);
    }

    private record CraftRequest(String target, int count) {
    }

    record SmeltingPlan(String inputId, String outputId, int count, long estimatedTicks, String statusCode) {
    }
}
