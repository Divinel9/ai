package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.function.Predicate;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Identifier;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class InventoryController {
    private static final int ESTIMATED_CAPACITY_STACKS = 36;
    private static final int OWNER_DELIVERY_THRESHOLD = 16;
    static final String REPORT_INVENTORY_CODE = "inventory.report";
    static final String REPORT_FULL_CODE = "inventory.full";
    static final String REPORT_LOW_FOOD_CODE = "inventory.low_food";
    static final int LOW_FOOD_ITEM_THRESHOLD = 5;
    static final int COBBLE_DISCARD_THRESHOLD = 128;
    private static final Map<String, Integer> DISCARD_THRESHOLDS = Map.of(
        "cobblestone", COBBLE_DISCARD_THRESHOLD,
        "dirt", 64,
        "gravel", 64
    );
    private static final Map<String, String> ENVIRONMENT_EQUIPMENT_RECOMMENDATIONS = Map.ofEntries(
        Map.entry("env:altitude:deep_mining", "env:equipment_recommend:pickaxe"),
        Map.entry("env:altitude:fall_danger", "env:equipment_recommend:water_bucket"),
        Map.entry("env:hazard:lava_nearby", "env:equipment_recommend:fire_resistance"),
        Map.entry("env:hazard:nether_fire_ambient", "env:equipment_recommend:fire_resistance"),
        Map.entry("env:surface:ice_slippery", "env:equipment_recommend:boots"),
        Map.entry("env:surface:powder_snow_danger", "env:equipment_recommend:leather_boots")
    );
    private static final Map<Item, Double> FOOD_RECOVERY_PRIORITY = Map.ofEntries(
        Map.entry(Items.GOLDEN_CARROT, 0.95D),
        Map.entry(Items.COOKED_BEEF, 0.90D),
        Map.entry(Items.COOKED_PORKCHOP, 0.88D),
        Map.entry(Items.COOKED_CHICKEN, 0.80D),
        Map.entry(Items.BREAD, 0.70D),
        Map.entry(Items.CARROT, 0.50D),
        Map.entry(Items.POTATO, 0.40D)
    );

    private final Map<Item, Integer> storedItems = new LinkedHashMap<>();
    private final EquipmentManager equipmentManager = new EquipmentManager();

    public record EquippedItem(ItemStack stack, EquipmentSlot slot) {}
    public record PlantingCrop(BlockState cropState, String cropType) {}
    public record InventoryFullRedirect(String statusCode, BlockPos containerPos) {}

    public static String recommendEnvironmentEquipment(String environmentStatusCode) {
        if (environmentStatusCode == null || environmentStatusCode.isBlank()) {
            return "";
        }
        return ENVIRONMENT_EQUIPMENT_RECOMMENDATIONS.getOrDefault(environmentStatusCode, "");
    }

    public void add(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        updateStoredAmount(stack.getItem(), stack.getCount());
    }

    public void clearStoredItems() {
        this.storedItems.clear();
    }

    public int getCount(Item item) {
        return this.storedItems.getOrDefault(item, 0);
    }

    public boolean consume(Item item, int amount) {
        int available = this.storedItems.getOrDefault(item, 0);
        if (available < amount) {
            return false;
        }
        decrement(item, amount);
        return true;
    }

    public boolean isEmpty() {
        return this.storedItems.isEmpty();
    }

    public int totalItemCount() {
        return this.storedItems.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int estimatedUsedStacks() {
        return this.storedItems.entrySet().stream()
            .mapToInt(entry -> Math.max(1, (int) Math.ceil((double) entry.getValue() / Math.max(1, entry.getKey().getMaxCount()))))
            .sum();
    }

    public int estimatedFreeCapacity() {
        return Math.max(0, ESTIMATED_CAPACITY_STACKS - estimatedUsedStacks());
    }

    public boolean isAlmostFull() {
        return isAlmostFullForTest(estimatedFreeCapacity());
    }

    public boolean isInventoryPressured() {
        return estimatedFreeCapacity() <= 4 || totalItemCount() >= OWNER_DELIVERY_THRESHOLD;
    }

    public int rareMaterialCount() {
        return this.storedItems.entrySet().stream()
            .filter(entry -> isRareMaterial(entry.getKey()))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    public int bulkMaterialCount() {
        return this.storedItems.entrySet().stream()
            .filter(entry -> isBulkMaterial(entry.getKey()))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    public boolean isHoldingRareMaterials() {
        return rareMaterialCount() > 0;
    }

    public boolean isLowValueBulkResource(String resource) {
        String normalized = normalizeTarget(resource);
        return switch (normalized) {
            case "wood", "stone", "dirt", "sand" -> true;
            default -> false;
        };
    }

    public boolean shouldPreserveRareMaterialBudgetFor(String resource) {
        return isHoldingRareMaterials() && estimatedFreeCapacity() <= 2 && isLowValueBulkResource(resource);
    }

    public StorageDecision chooseStorageDecision(CompanionEntity companion, ServerPlayerEntity owner) {
        if (this.storedItems.isEmpty()) {
            return StorageDecision.KEEP;
        }
        int total = totalItemCount();
        int freeCapacity = estimatedFreeCapacity();
        int rareMaterials = rareMaterialCount();
        double ownerHandoffBias = ownerHandoffBias(companion);
        double containerHandoffBias = containerHandoffBias(companion);
        Optional<PointOfInterestMemory> shelterContainer = nearbyShelterContainer(companion);
        if (rareMaterials >= 2 && shelterContainer.isPresent() && freeCapacity <= 6) {
            return StorageDecision.STORE_IN_NEARBY_CONTAINER;
        }
        if (rareMaterials >= 4 && owner != null && companion.squaredDistanceTo(owner) <= 36.0D && ownerHandoffBias >= 0.45D) {
            return StorageDecision.DELIVER_TO_OWNER;
        }
        if (total >= 12 && shelterContainer.isPresent() && containerHandoffBias >= 0.35D) {
            return StorageDecision.STORE_IN_NEARBY_CONTAINER;
        }
        if (owner != null && (total >= OWNER_DELIVERY_THRESHOLD || companion.squaredDistanceTo(owner) <= 9.0D) && ownerHandoffBias >= 0.35D) {
            return StorageDecision.DELIVER_TO_OWNER;
        }
        if (total >= 8
            && containerHandoffBias >= 0.35D
            && nearbyContainer(companion).isPresent()) {
            return StorageDecision.STORE_IN_NEARBY_CONTAINER;
        }
        if (owner != null && ownerHandoffBias >= 0.65D && companion.squaredDistanceTo(owner) <= 16.0D) {
            return StorageDecision.DELIVER_TO_OWNER;
        }
        return StorageDecision.KEEP;
    }

    public StorageDecision chooseExpectedPostGatherStorageDecision(CompanionEntity companion, ServerPlayerEntity owner) {
        StorageDecision immediate = chooseStorageDecision(companion, owner);
        if (immediate != StorageDecision.KEEP || !this.storedItems.isEmpty()) {
            return immediate;
        }

        double ownerHandoffBias = ownerHandoffBias(companion);
        double containerHandoffBias = containerHandoffBias(companion);
        boolean hasNearbyContainer = nearbyShelterContainer(companion).isPresent() || nearbyContainer(companion).isPresent();
        boolean ownerNearby = owner != null && companion.squaredDistanceTo(owner) <= 36.0D;
        boolean ownerClose = owner != null && companion.squaredDistanceTo(owner) <= 9.0D;

        if (hasNearbyContainer && containerHandoffBias >= 0.35D && (!ownerNearby || containerHandoffBias >= ownerHandoffBias)) {
            return StorageDecision.STORE_IN_NEARBY_CONTAINER;
        }
        if (ownerNearby && ownerHandoffBias >= 0.35D) {
            return StorageDecision.DELIVER_TO_OWNER;
        }
        if (hasNearbyContainer && containerHandoffBias >= 0.2D) {
            return StorageDecision.STORE_IN_NEARBY_CONTAINER;
        }
        if (ownerClose) {
            return StorageDecision.DELIVER_TO_OWNER;
        }
        return StorageDecision.KEEP;
    }

    private double ownerHandoffBias(CompanionEntity companion) {
        double successBias = companion.getMemorySystem().getActionOutcome("gather_store_owner").successRate();
        double playerBias = companion.getPlayerPreferenceModel().storageOwnerBias();
        double episodeBias = companion.getMemorySystem().getActionOutcome("episode_inventory_deliver_to_owner").successRate();
        double feedbackBias = companion.getMemorySystem().getActionOutcome("player_feedback_inventory_deliver_to_owner").successRate();
        double strategyBias = clampStrategy(companion.getMemorySystem().getStrategyValue("inventory_deliver_to_owner"));
        double semanticBias = semanticStorageBias(companion, true);
        return successBias * 0.24D + playerBias * 0.16D + episodeBias * 0.20D + feedbackBias * 0.12D + strategyBias * 0.14D + semanticBias * 0.14D;
    }

    private double containerHandoffBias(CompanionEntity companion) {
        double successBias = companion.getMemorySystem().getActionOutcome("gather_store_container").successRate();
        double playerBias = companion.getPlayerPreferenceModel().storageContainerBias();
        double episodeBias = companion.getMemorySystem().getActionOutcome("episode_inventory_store_in_container").successRate();
        double feedbackBias = companion.getMemorySystem().getActionOutcome("player_feedback_inventory_store_in_container").successRate();
        double strategyBias = clampStrategy(companion.getMemorySystem().getStrategyValue("inventory_store_in_container"));
        double semanticBias = semanticStorageBias(companion, false);
        return successBias * 0.24D + playerBias * 0.16D + episodeBias * 0.20D + feedbackBias * 0.12D + strategyBias * 0.14D + semanticBias * 0.14D;
    }

    private double clampStrategy(double strategyValue) {
        return Math.max(0.0D, Math.min(1.0D, 0.5D + strategyValue * 0.35D));
    }

    private double semanticStorageBias(CompanionEntity companion, boolean ownerBias) {
        int total = Math.max(1, totalItemCount());
        double rareShare = (double) rareMaterialCount() / total;
        double bulkShare = (double) bulkMaterialCount() / total;
        double mixedShare = Math.max(0.0D, 1.0D - rareShare - bulkShare);
        double rareBias = ownerBias
            ? companion.getPlayerPreferenceModel().storageOwnerBiasForClass("rare")
            : companion.getPlayerPreferenceModel().storageContainerBiasForClass("rare");
        double bulkBias = ownerBias
            ? companion.getPlayerPreferenceModel().storageOwnerBiasForClass("bulk")
            : companion.getPlayerPreferenceModel().storageContainerBiasForClass("bulk");
        double defaultBias = ownerBias
            ? companion.getPlayerPreferenceModel().storageOwnerBias()
            : companion.getPlayerPreferenceModel().storageContainerBias();
        return rareBias * rareShare + bulkBias * bulkShare + defaultBias * mixedShare;
    }

    private Optional<PointOfInterestMemory> nearbyShelterContainer(CompanionEntity companion) {
        Optional<PointOfInterestMemory> nearbyShelter = companion.getMemorySystem().findNearestPointOfInterest("shelter", companion.getBlockPos(), 24.0D);
        return nearbyShelter.flatMap(shelter -> companion.getMemorySystem().findNearestPointOfInterest("container", shelter.position(), 10.0D));
    }

    private Optional<PointOfInterestMemory> nearbyContainer(CompanionEntity companion) {
        return companion.getMemorySystem().findNearestPointOfInterest("container", companion.getBlockPos(), 16.0D);
    }

    public static String generateInventoryReport(List<ItemStack> inventory) {
        List<ItemStack> safeInventory = inventory == null ? List.of() : inventory.stream()
            .filter(stack -> stack != null && !stack.isEmpty())
            .map(ItemStack::copy)
            .toList();
        int usedSlots = safeInventory.size();
        int freeSlots = Math.max(0, ESTIMATED_CAPACITY_STACKS - usedSlots);
        ValuableItemProtector protector = new ValuableItemProtector();
        long valuables = safeInventory.stream().filter(protector::isValuable).count();
        int foodCount = safeInventory.stream()
            .filter(stack -> {
                String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
                return itemId.contains("bread") || itemId.contains("cooked_") || itemId.contains("apple") || itemId.contains("potato") || itemId.contains("carrot");
            })
            .mapToInt(ItemStack::getCount)
            .sum();
        String status = freeSlots == 0 ? REPORT_FULL_CODE : (foodCount < LOW_FOOD_ITEM_THRESHOLD ? REPORT_LOW_FOOD_CODE : REPORT_INVENTORY_CODE);
        return status + ":slots_free=" + freeSlots + ":valuables=" + valuables + ":food=" + foodCount;
    }

    public String summary() {
        if (this.storedItems.isEmpty()) {
            return "empty";
        }
        StringJoiner joiner = new StringJoiner(", ");
        this.storedItems.forEach((item, count) -> joiner.add(count + "x" + itemId(item)));
        return joiner.toString();
    }

    public boolean deliverToOwner(ServerPlayerEntity owner) {
        return deliverMatchingToOwner(owner, "");
    }

    public int countMatchingTarget(String requestedTarget) {
        String normalizedTarget = normalizeTarget(requestedTarget);
        return this.storedItems.entrySet().stream()
            .filter(entry -> matchesTarget(entry.getKey(), normalizedTarget))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    public int countExactTarget(String requestedTarget) {
        String normalizedTarget = normalizeTarget(requestedTarget);
        return this.storedItems.entrySet().stream()
            .filter(entry -> matchesExactTarget(entry.getKey(), normalizedTarget))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    public int countBuildingMaterialUnits(BlockState state) {
        String target = buildingMaterialTarget(state);
        if (target.isBlank()) {
            return 0;
        }
        return countMatchingTarget(target);
    }

    public boolean consumeBuildingMaterial(BlockState state) {
        String target = buildingMaterialTarget(state);
        if (target.isBlank()) {
            return false;
        }
        return extractMatchingStacks(target, 1).stream()
            .mapToInt(ItemStack::getCount)
            .sum() > 0;
    }
    public boolean takeMatchingFromOwner(ServerPlayerEntity owner, String requestedTarget) {
        return takeMatchingFromOwner(owner, requestedTarget, 0);
    }

    public boolean takeMatchingFromOwner(ServerPlayerEntity owner, String requestedTarget, int requestedAmount) {
        if (owner == null) return false;
        int remaining = normalizeRequestedAmount(requestedAmount);
        boolean moved = false;
        Inventory inventory = owner.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || !matchesTarget(stack.getItem(), requestedTarget)) {
                continue;
            }
            int movedCount = remaining == Integer.MAX_VALUE ? stack.getCount() : Math.min(stack.getCount(), remaining);
            if (movedCount <= 0) {
                break;
            }
            ItemStack extracted = stack.split(movedCount);
            add(extracted);
            moved = true;
            if (stack.isEmpty()) {
                inventory.setStack(slot, ItemStack.EMPTY);
            }
            if (remaining != Integer.MAX_VALUE) {
                remaining -= movedCount;
                if (remaining <= 0) {
                    break;
                }
            }
        }
        inventory.markDirty();
        return moved;
    }

    public boolean deliverMatchingToOwner(ServerPlayerEntity owner, String requestedTarget) {
        return deliverMatchingToOwner(owner, requestedTarget, 0);
    }

    public boolean deliverMatchingToOwner(ServerPlayerEntity owner, String requestedTarget, int requestedAmount) {
        int remaining = normalizeRequestedAmount(requestedAmount);
        List<ItemStack> extracted = extractMatchingStacks(requestedTarget, requestedAmount);
        boolean moved = false;
        for (ItemStack stack : extracted) {
            if (stack.isEmpty()) {
                continue;
            }
            if (remaining != Integer.MAX_VALUE && stack.getCount() > remaining) {
                ItemStack leftover = stack.split(stack.getCount() - remaining);
                returnStack(leftover);
            }
            ItemStack transfer = stack.copy();
            boolean inserted = owner.getInventory().insertStack(transfer);
            int insertedCount = stack.getCount() - transfer.getCount();
            if (inserted || insertedCount > 0) {
                moved = true;
                if (transfer.getCount() > 0) {
                    returnStack(transfer);
                }
                if (remaining != Integer.MAX_VALUE) {
                    remaining -= insertedCount;
                    if (remaining <= 0) {
                        break;
                    }
                }
            } else {
                returnStack(stack);
            }
        }
        owner.getInventory().markDirty();
        return moved;
    }

    public boolean storeMatchingInInventory(Inventory inventory, String requestedTarget) {
        return storeMatchingInInventory(inventory, requestedTarget, 0);
    }

    public boolean storeMatchingInInventory(Inventory inventory, String requestedTarget, int requestedAmount) {
        List<ItemStack> extracted = extractMatchingStacks(requestedTarget, requestedAmount);
        boolean moved = false;
        for (ItemStack stack : extracted) {
            ItemStack remaining = insertIntoInventory(inventory, stack);
            int insertedCount = stack.getCount() - remaining.getCount();
            if (insertedCount > 0) {
                moved = true;
            }
            if (!remaining.isEmpty()) {
                returnStack(remaining);
            }
        }
        if (moved) {
            inventory.markDirty();
        }
        return moved;
    }

    public boolean retrieveMatchingFromInventory(Inventory inventory, String requestedTarget) {
        return retrieveMatchingFromInventory(inventory, requestedTarget, 0);
    }

    public boolean retrieveMatchingFromInventory(Inventory inventory, String requestedTarget, int requestedAmount) {
        int remaining = normalizeRequestedAmount(requestedAmount);
        boolean moved = false;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || !matchesTarget(stack.getItem(), requestedTarget)) {
                continue;
            }
            int movedCount = remaining == Integer.MAX_VALUE ? stack.getCount() : Math.min(stack.getCount(), remaining);
            if (movedCount <= 0) {
                break;
            }
            ItemStack extracted = stack.split(movedCount);
            add(extracted);
            moved = true;
            if (stack.isEmpty()) {
                inventory.setStack(slot, ItemStack.EMPTY);
            }
            if (remaining != Integer.MAX_VALUE) {
                remaining -= movedCount;
                if (remaining <= 0) {
                    break;
                }
            }
        }
        if (moved) {
            inventory.markDirty();
        }
        return moved;
    }

    public ItemStack extractSmeltInput(String requestedTarget) {
        return consumeByMatcher(item -> matchesSmeltInput(item, requestedTarget), 1).orElse(ItemStack.EMPTY);
    }

    public ItemStack extractFuelItem() {
        return consumeAny(1, Items.COAL, Items.CHARCOAL, Items.COAL_BLOCK, Items.OAK_PLANKS, Items.OAK_LOG).orElse(ItemStack.EMPTY);
    }

    public Optional<ItemStack> craftRecipe(String requestedTarget) {
        return switch (normalizeCraftRecipeTarget(requestedTarget)) {
            case "torch" -> craftTorchRecipe();
            case "chest" -> craftChestRecipe();
            case "furnace" -> craftFurnaceRecipe();
            case "bread" -> craftBreadRecipe();
            case "stick" -> craftStickRecipe();
            case "ladder" -> craftLadderRecipe();
            case "planks" -> craftPlanksRecipe();
            case "crafting_table" -> craftCraftingTableRecipe();
            case "fence" -> craftFenceRecipe();
            case "slab" -> craftSlabRecipe();
            case "wooden_pickaxe" -> craftWoodenPickaxeRecipe();
            case "iron_pickaxe" -> craftIronPickaxeRecipe();
            case "diamond_sword" -> craftDiamondSwordRecipe();
            case "iron_chestplate" -> craftIronChestplateRecipe();
            case "bucket" -> craftBucketRecipe();
            case "white_bed" -> craftBedRecipe();
            case "oak_door" -> craftDoorRecipe();
            default -> Optional.empty();
        };
    }

    public List<String> listCraftableTargets() {
        List<String> craftable = new ArrayList<>();
        for (String target : List.of(
            "stick",
            "planks",
            "torch",
            "crafting_table",
            "bread",
            "chest",
            "furnace",
            "ladder",
            "fence",
            "slab",
            "wooden_pickaxe",
            "iron_pickaxe",
            "diamond_sword",
            "iron_chestplate",
            "bucket",
            "white_bed",
            "oak_door"
        )) {
            if (canCraftRecipe(target)) {
                craftable.add(target);
            }
        }
        return craftable;
    }

    public boolean canCraftRecipe(String requestedTarget) {
        String normalized = normalizeCraftRecipeTarget(requestedTarget);
        return switch (normalized) {
            case "torch" -> countMatchingTarget("coal") + countMatchingTarget("charcoal") > 0 && countMatchingTarget("stick") > 0;
            case "chest" -> matchingInventoryCount("planks") >= 8;
            case "furnace" -> matchingInventoryCount("cobblestone") + matchingInventoryCount("stone") >= 8;
            case "bread" -> this.storedItems.getOrDefault(Items.WHEAT, 0) >= 3;
            case "stick" -> matchingInventoryCount("planks") >= 2;
            case "ladder" -> this.storedItems.getOrDefault(Items.STICK, 0) >= 7;
            case "planks" -> matchingInventoryCount("log") + matchingInventoryCount("wood") >= 1;
            case "crafting_table" -> matchingInventoryCount("planks") >= 4;
            case "fence" -> this.storedItems.getOrDefault(Items.STICK, 0) >= 4 && matchingInventoryCount("planks") >= 2;
            case "slab" -> matchingInventoryCount("planks") >= 3;
            case "wooden_pickaxe" -> matchingInventoryCount("planks") >= 3 && this.storedItems.getOrDefault(Items.STICK, 0) >= 2;
            case "iron_pickaxe" -> this.storedItems.getOrDefault(Items.IRON_INGOT, 0) >= 3 && this.storedItems.getOrDefault(Items.STICK, 0) >= 2;
            case "diamond_sword" -> this.storedItems.getOrDefault(Items.DIAMOND, 0) >= 2 && this.storedItems.getOrDefault(Items.STICK, 0) >= 1;
            case "iron_chestplate" -> this.storedItems.getOrDefault(Items.IRON_INGOT, 0) >= 8;
            case "bucket" -> this.storedItems.getOrDefault(Items.IRON_INGOT, 0) >= 3;
            case "white_bed" -> matchingInventoryCount("wool") >= 3 && matchingInventoryCount("planks") >= 3;
            case "oak_door" -> matchingInventoryCount("planks") >= 6;
            default -> false;
        };
    }

    public Map<String, Integer> missingCraftMaterials(String requestedTarget) {
        String normalized = normalizeCraftRecipeTarget(requestedTarget);
        Map<String, Integer> missing = new LinkedHashMap<>();
        switch (normalized) {
            case "torch" -> {
                addMissingMaterial(missing, "coal", 1 - (countMatchingTarget("coal") + countMatchingTarget("charcoal")));
                addMissingMaterial(missing, "stick", 1 - countMatchingTarget("stick"));
            }
            case "chest" -> addMissingMaterial(missing, "planks", 8 - matchingInventoryCount("planks"));
            case "furnace" -> addMissingMaterial(missing, "cobblestone", 8 - (matchingInventoryCount("cobblestone") + matchingInventoryCount("stone")));
            case "bread" -> addMissingMaterial(missing, "wheat", 3 - this.storedItems.getOrDefault(Items.WHEAT, 0));
            case "stick" -> addMissingMaterial(missing, "planks", 2 - matchingInventoryCount("planks"));
            case "ladder" -> addMissingMaterial(missing, "stick", 7 - this.storedItems.getOrDefault(Items.STICK, 0));
            case "planks" -> addMissingMaterial(missing, "log", 1 - (matchingInventoryCount("log") + matchingInventoryCount("wood")));
            case "crafting_table" -> addMissingMaterial(missing, "planks", 4 - matchingInventoryCount("planks"));
            case "fence" -> {
                addMissingMaterial(missing, "planks", 2 - matchingInventoryCount("planks"));
                addMissingMaterial(missing, "stick", 4 - this.storedItems.getOrDefault(Items.STICK, 0));
            }
            case "slab" -> addMissingMaterial(missing, "planks", 3 - matchingInventoryCount("planks"));
            case "wooden_pickaxe" -> {
                addMissingMaterial(missing, "planks", 3 - matchingInventoryCount("planks"));
                addMissingMaterial(missing, "stick", 2 - this.storedItems.getOrDefault(Items.STICK, 0));
            }
            case "iron_pickaxe" -> {
                addMissingMaterial(missing, "iron_ingot", 3 - this.storedItems.getOrDefault(Items.IRON_INGOT, 0));
                addMissingMaterial(missing, "stick", 2 - this.storedItems.getOrDefault(Items.STICK, 0));
            }
            case "diamond_sword" -> {
                addMissingMaterial(missing, "diamond", 2 - this.storedItems.getOrDefault(Items.DIAMOND, 0));
                addMissingMaterial(missing, "stick", 1 - this.storedItems.getOrDefault(Items.STICK, 0));
            }
            case "iron_chestplate" -> addMissingMaterial(missing, "iron_ingot", 8 - this.storedItems.getOrDefault(Items.IRON_INGOT, 0));
            case "bucket" -> addMissingMaterial(missing, "iron_ingot", 3 - this.storedItems.getOrDefault(Items.IRON_INGOT, 0));
            case "white_bed" -> {
                addMissingMaterial(missing, "wool", 3 - matchingInventoryCount("wool"));
                addMissingMaterial(missing, "planks", 3 - matchingInventoryCount("planks"));
            }
            case "oak_door" -> addMissingMaterial(missing, "planks", 6 - matchingInventoryCount("planks"));
            default -> {
            }
        }
        return missing;
    }

    public boolean hasMatchingEquipment(String requestedTarget) {
        String normalizedTarget = normalizeTarget(requestedTarget);
        return this.storedItems.keySet().stream().anyMatch(item -> matchesEquipmentTarget(item, normalizedTarget));
    }

    public Optional<EquippedItem> extractEquipment(String requestedTarget) {
        String normalizedTarget = normalizeTarget(requestedTarget);
        for (Item item : List.copyOf(this.storedItems.keySet())) {
            if (!matchesEquipmentTarget(item, normalizedTarget)) {
                continue;
            }
            decrement(item, 1);
            return Optional.of(new EquippedItem(new ItemStack(item), preferredEquipmentSlot(item)));
        }
        return Optional.empty();
    }

    public boolean hasPickaxeAtLeastTier(int minimumTier) {
        return this.storedItems.keySet().stream().anyMatch(item -> pickaxeTier(item) >= minimumTier);
    }

    public Optional<EquippedItem> extractBestPickaxeAtLeastTier(int minimumTier) {
        Optional<Item> bestMatch = this.storedItems.keySet().stream()
            .filter(item -> pickaxeTier(item) >= minimumTier)
            .min(Comparator.comparingInt(InventoryController::pickaxeTier).thenComparing(this::itemId));
        if (bestMatch.isEmpty()) {
            return Optional.empty();
        }
        Item item = bestMatch.get();
        decrement(item, 1);
        return Optional.of(new EquippedItem(new ItemStack(item), preferredEquipmentSlot(item)));
    }

    public Optional<EquippedItem> findBestPickaxeFor(String blockId) {
        Optional<Item> bestMatch = this.storedItems.keySet().stream()
            .filter(item -> pickaxeTier(item) > 0)
            .max(Comparator.comparingInt(InventoryController::pickaxeTier));
        if (bestMatch.isEmpty()) {
            return Optional.empty();
        }
        Item item = bestMatch.get();
        return Optional.of(new EquippedItem(new ItemStack(item), preferredEquipmentSlot(item)));
    }

    public Optional<EquippedItem> extractBestToolForBlock(String blockId, int requiredPickaxeTier) {
        String bestTool = EquipmentManager.selectBestToolId(blockId);
        if ("pickaxe".equals(bestTool)) {
            Optional<EquippedItem> pickaxe = findBestPickaxeFor(blockId);
            if (pickaxe.isPresent()) {
                decrement(pickaxe.get().stack().getItem(), 1);
                return pickaxe;
            }
            return extractBestPickaxeAtLeastTier(requiredPickaxeTier);
        }
        return extractEquipment(bestTool);
    }

    public Optional<InventoryFullRedirect> checkInventoryFull(CompanionEntity companion) {
        if (!isAlmostFull()) {
            return Optional.empty();
        }
        Optional<PointOfInterestMemory> containerMemory = nearbyShelterContainer(companion).or(() -> nearbyContainer(companion));
        return containerMemory
            .map(memory -> new InventoryFullRedirect("dig:inventory_full:container", memory.position().toImmutable()))
            .or(() -> Optional.of(new InventoryFullRedirect("dig:inventory_full", null)));
    }

    public boolean shouldDiscard(Item item, int count) {
        if (item == null || count <= 0) {
            return false;
        }
        return shouldDiscardForTest(Registries.ITEM.getId(item).getPath(), count);
    }

    public Map<String, List<ItemStack>> categorizeInventory() {
        Map<String, List<ItemStack>> categories = new LinkedHashMap<>();
        categories.put("combat", new ArrayList<>());
        categories.put("build", new ArrayList<>());
        categories.put("food", new ArrayList<>());
        categories.put("misc", new ArrayList<>());
        for (Map.Entry<Item, Integer> entry : this.storedItems.entrySet()) {
            Item item = entry.getKey();
            int count = entry.getValue();
            if (count <= 0) {
                continue;
            }
            String itemId = itemId(item);
            String category = switch (classifyCategory(itemId)) {
                case "combat" -> "combat";
                case "build" -> "build";
                case "food" -> "food";
                default -> "misc";
            };
            categories.get(category).addAll(stacksForItem(item, count));
        }
        return Map.copyOf(categories);
    }

    public Map<String, Integer> getDiscardPolicy() {
        return DISCARD_THRESHOLDS;
    }

    public boolean isInventoryPressureRelieved() {
        return estimatedFreeCapacity() > 8 && totalItemCount() < OWNER_DELIVERY_THRESHOLD;
    }

    public Optional<PlantingCrop> extractPlantableCrop(String requestedTarget) {
        String normalizedTarget = normalizeTarget(requestedTarget);
        for (Item item : List.copyOf(this.storedItems.keySet())) {
            Optional<PlantingCrop> planting = plantingCropFor(item);
            if (planting.isEmpty() || !matchesPlantingTarget(planting.get().cropType(), normalizedTarget)) {
                continue;
            }
            decrement(item, 1);
            return planting;
        }
        return Optional.empty();
    }

    public ItemStack extractAnimalBreedingFood(AnimalEntity animal) {
        for (Item item : List.copyOf(this.storedItems.keySet())) {
            ItemStack candidate = new ItemStack(item);
            if (!animal.isBreedingItem(candidate)) {
                continue;
            }
            decrement(item, 1);
            return candidate;
        }
        return ItemStack.EMPTY;
    }

    public boolean hasBreedingFoodFor(AnimalEntity animal) {
        return this.storedItems.keySet().stream().anyMatch(item -> animal.isBreedingItem(new ItemStack(item)));
    }

    public int breedingFoodScoreFor(AnimalEntity animal) {
        return this.storedItems.entrySet().stream()
            .filter(entry -> animal.isBreedingItem(new ItemStack(entry.getKey())))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    public String preferredAnimalTarget() {
        int cowScore = breedingFoodScoreForType("cow");
        int sheepScore = breedingFoodScoreForType("sheep");
        int pigScore = breedingFoodScoreForType("pig");
        int chickenScore = breedingFoodScoreForType("chicken");
        int rabbitScore = breedingFoodScoreForType("rabbit");
        int best = Math.max(cowScore, Math.max(sheepScore, Math.max(pigScore, Math.max(chickenScore, rabbitScore))));
        if (best <= 0) {
            return "";
        }
        if (best == cowScore) {
            return "cow";
        }
        if (best == sheepScore) {
            return "sheep";
        }
        if (best == pigScore) {
            return "pig";
        }
        if (best == chickenScore) {
            return "chicken";
        }
        return "rabbit";
    }

    public String preferredPlantingTarget() {
        int wheatScore = plantingInventoryScore("wheat");
        int carrotScore = plantingInventoryScore("carrot");
        int potatoScore = plantingInventoryScore("potato");
        int beetrootScore = plantingInventoryScore("beetroot");
        int best = Math.max(wheatScore, Math.max(carrotScore, Math.max(potatoScore, beetrootScore)));
        if (best <= 0) {
            return "";
        }
        if (best == wheatScore) {
            return "wheat";
        }
        if (best == carrotScore) {
            return "carrot";
        }
        if (best == potatoScore) {
            return "potato";
        }
        return "beetroot";
    }

    public Optional<ItemStack> extractUtilityItem(Item item) {
        return consumeExact(item, 1) ? Optional.of(new ItemStack(item)) : Optional.empty();
    }

    public Optional<ItemStack> extractPreferredFood() {
        return this.storedItems.keySet().stream()
            .filter(FOOD_RECOVERY_PRIORITY::containsKey)
            .max(Comparator.comparingDouble(item -> FOOD_RECOVERY_PRIORITY.getOrDefault(item, 0.0D)))
            .filter(item -> consumeExact(item, 1))
            .map(ItemStack::new);
    }

    public boolean hasFoodItems() {
        return this.storedItems.keySet().stream().anyMatch(FOOD_RECOVERY_PRIORITY::containsKey);
    }

    public Optional<String> preferredFoodTargetId() {
        return this.storedItems.keySet().stream()
            .filter(FOOD_RECOVERY_PRIORITY::containsKey)
            .max(Comparator.comparingDouble(item -> FOOD_RECOVERY_PRIORITY.getOrDefault(item, 0.0D)))
            .map(this::itemId);
    }

    public ItemStack extractJukeboxDisc(String requestedTarget) {
        String normalizedTarget = normalizeJukeboxTarget(requestedTarget);
        for (Item item : List.copyOf(this.storedItems.keySet())) {
            if (!isJukeboxDisc(item) || !matchesJukeboxDiscTarget(item, normalizedTarget)) {
                continue;
            }
            decrement(item, 1);
            return new ItemStack(item);
        }
        return ItemStack.EMPTY;
    }

    public void returnStack(ItemStack stack) {
        add(stack);
    }

    public List<ItemStack> extractMatchingStacks(String requestedTarget) {
        return extractMatchingStacks(requestedTarget, 0);
    }

    public List<ItemStack> extractMatchingStacks(String requestedTarget, int requestedAmount) {
        String normalizedTarget = normalizeTarget(requestedTarget);
        int remaining = normalizeRequestedAmount(requestedAmount);

        // Phase 1: Try exact item ID match first to avoid fuzzy mismatches
        //          e.g. "cooked_beef" should not match "bee" or "beef_stew" before "cooked_beef"
        List<Item> exactMatches = new ArrayList<>();
        List<Item> fuzzyMatches = new ArrayList<>();
        for (Item item : List.copyOf(this.storedItems.keySet())) {
            String id = itemId(item);
            if (id.equals(normalizedTarget)) {
                exactMatches.add(item);
            } else if (matchesTarget(item, normalizedTarget)) {
                fuzzyMatches.add(item);
            }
        }

        // Use exact matches if available, otherwise fall back to fuzzy
        List<Item> candidates = exactMatches.isEmpty() ? fuzzyMatches : exactMatches;

        List<ItemStack> extracted = new ArrayList<>();
        for (Item item : candidates) {
            int available = this.storedItems.getOrDefault(item, 0);
            int moveCount = remaining == Integer.MAX_VALUE ? available : Math.min(available, remaining);
            while (moveCount > 0) {
                int stackSize = Math.min(moveCount, item.getMaxCount());
                extracted.add(new ItemStack(item, stackSize));
                moveCount -= stackSize;
            }
            decrement(item, remaining == Integer.MAX_VALUE ? available : Math.min(available, remaining));
            if (remaining != Integer.MAX_VALUE) {
                remaining -= Math.min(available, remaining);
                if (remaining <= 0) {
                    break;
                }
            }
        }
        return extracted;
    }

    public boolean sortStoredItems() {
        if (this.storedItems.isEmpty()) {
            return false;
        }
        LinkedHashMap<Item, Integer> sorted = this.storedItems.entrySet().stream()
            .sorted(
                Comparator.comparingInt((Map.Entry<Item, Integer> entry) -> categoryPriority(classifyCategory(itemId(entry.getKey()))))
                    .thenComparing(entry -> itemId(entry.getKey()))
                    .thenComparingInt(Map.Entry<Item, Integer>::getValue)
            )
            .collect(java.util.stream.Collectors.toMap(
                Map.Entry::getKey,
                Map.Entry::getValue,
                (left, right) -> left,
                LinkedHashMap::new
            ));
        boolean changed = !new ArrayList<>(this.storedItems.keySet()).equals(new ArrayList<>(sorted.keySet()));
        this.storedItems.clear();
        this.storedItems.putAll(sorted);
        return changed || this.storedItems.size() > 1;
    }

    public Map<String, Integer> snapshotStoredItemCounts() {
        LinkedHashMap<String, Integer> snapshot = new LinkedHashMap<>();
        this.storedItems.entrySet().stream()
            .sorted(
                Comparator.comparingInt((Map.Entry<Item, Integer> entry) -> categoryPriority(classifyCategory(itemId(entry.getKey()))))
                    .thenComparing(entry -> itemId(entry.getKey()))
            )
            .forEach(entry -> snapshot.put(itemId(entry.getKey()), entry.getValue()));
        return java.util.Collections.unmodifiableMap(snapshot);
    }

    public void replaceStoredItemCounts(Map<String, Integer> counts) {
        this.storedItems.clear();
        if (counts == null || counts.isEmpty()) {
            return;
        }
        counts.forEach((itemId, count) -> {
            if (itemId == null || itemId.isBlank() || count <= 0) {
                return;
            }
            Identifier identifier = Identifier.tryParse(itemId.contains(":") ? itemId : "minecraft:" + itemId);
            if (identifier == null || !Registries.ITEM.containsId(identifier)) {
                return;
            }
            Item item = Registries.ITEM.get(identifier);
            if (item != Items.AIR) {
                this.storedItems.put(item, count);
            }
        });
    }

    public int storedItemTypeCount() {
        return this.storedItems.size();
    }

    public double categoryShare(String category) {
        if (this.storedItems.isEmpty()) {
            return 0.0D;
        }
        String normalizedCategory = category == null ? "" : category.toLowerCase(Locale.ROOT);
        int matching = this.storedItems.entrySet().stream()
            .filter(entry -> normalizedCategory.equals(classifyCategory(itemId(entry.getKey()))))
            .mapToInt(Map.Entry::getValue)
            .sum();
        return (double) matching / Math.max(1, totalItemCount());
    }

    private ItemStack insertIntoInventory(Inventory inventory, ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack current = inventory.getStack(slot);
            if (current.isEmpty()) {
                inventory.setStack(slot, remaining.copy());
                return ItemStack.EMPTY;
            }
            if (!ItemStack.areItemsAndComponentsEqual(current, remaining) || current.getCount() >= current.getMaxCount()) {
                continue;
            }
            int transferable = Math.min(current.getMaxCount() - current.getCount(), remaining.getCount());
            current.increment(transferable);
            remaining.decrement(transferable);
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        return remaining;
    }

    private void updateStoredAmount(Item item, int delta) {
        if (delta == 0) {
            return;
        }
        this.storedItems.merge(item, delta, Integer::sum);
        if (this.storedItems.getOrDefault(item, 0) <= 0) {
            this.storedItems.remove(item);
        }
    }

    private void decrement(Item item, int amount) {
        updateStoredAmount(item, -amount);
    }

    private boolean matchesTarget(Item item, String requestedTarget) {
        String normalizedTarget = normalizeTarget(requestedTarget);
        if (normalizedTarget.isBlank() || normalizedTarget.equals("all") || normalizedTarget.equals("carried")) {
            return true;
        }

        String id = itemId(item);
        if (id.contains(normalizedTarget)) {
            return true;
        }

        return switch (normalizedTarget) {
            case "wood" -> id.contains("log") || id.contains("wood") || id.contains("stem") || id.contains("hyphae");
            case "planks" -> id.contains("planks");
            case "ore" -> id.contains("ore") || id.contains("raw_iron") || id.contains("raw_gold");
            case "stone" -> id.contains("stone") || id.contains("cobblestone") || id.contains("deepslate");
            case "sand" -> id.contains("sand");
            case "dirt" -> id.contains("dirt") || id.contains("grass_block") || id.contains("coarse_dirt");
            case "food" -> id.contains("bread")
                || id.contains("beef")
                || id.contains("pork")
                || id.contains("chicken")
                || id.contains("mutton")
                || id.contains("rabbit")
                || id.contains("potato")
                || id.contains("carrot")
                || id.contains("apple");
            case "glass" -> id.contains("glass");
            case "meat" -> id.contains("beef") || id.contains("pork") || id.contains("chicken") || id.contains("mutton") || id.contains("rabbit") || id.contains("salmon") || id.contains("cod");
            case "arrow" -> id.contains("arrow");
            case "seed" -> id.contains("seed");
            case "iron" -> id.contains("iron");
            case "coal" -> id.contains("coal");
            default -> false;
        };
    }

    public static boolean matchesExactTargetId(String itemId, String requestedTarget) {
        if (itemId == null || requestedTarget == null) {
            return false;
        }
        String normalizedItemId = itemId.toLowerCase(Locale.ROOT).trim();
        String normalizedTarget = requestedTarget.toLowerCase(Locale.ROOT).trim();
        if (normalizedTarget.isBlank() || normalizedTarget.equals("all") || normalizedTarget.equals("carried")) {
            return true;
        }
        return normalizedItemId.equals(normalizedTarget);
    }

    private boolean matchesExactTarget(Item item, String requestedTarget) {
        return matchesExactTargetId(itemId(item), normalizeTarget(requestedTarget));
    }

    private boolean matchesSmeltInput(Item item, String requestedTarget) {
        String normalizedTarget = normalizeTarget(requestedTarget);
        String id = itemId(item);
        if (normalizedTarget.isBlank()) {
            return id.contains("raw_iron")
                || id.contains("raw_gold")
                || item == Items.SAND
                || id.contains("raw_beef")
                || id.contains("raw_porkchop")
                || id.contains("raw_chicken")
                || id.contains("raw_mutton")
                || id.contains("raw_rabbit");
        }
        return switch (normalizedTarget) {
            case "glass", "sand" -> item == Items.SAND || item == Items.RED_SAND;
            case "iron" -> item == Items.RAW_IRON;
            case "gold" -> item == Items.RAW_GOLD;
            case "meat", "food" -> id.contains("raw_beef")
                || id.contains("raw_porkchop")
                || id.contains("raw_chicken")
                || id.contains("raw_mutton")
                || id.contains("raw_rabbit");
            default -> matchesTarget(item, normalizedTarget);
        };
    }

    private boolean matchesJukeboxDiscTarget(Item item, String requestedTarget) {
        if (requestedTarget.isBlank()
            || requestedTarget.equals("jukebox")
            || requestedTarget.equals("music")
            || requestedTarget.equals("record")
            || requestedTarget.equals("disc")
            || requestedTarget.equals("music_disc")) {
            return true;
        }
        return itemId(item).contains(requestedTarget);
    }

    private boolean matchesEquipmentTarget(Item item, String requestedTarget) {
        String id = itemId(item);
        if (requestedTarget.isBlank()) {
            return id.contains("sword")
                || id.contains("axe")
                || id.contains("pickaxe")
                || id.contains("shovel")
                || id.contains("hoe")
                || id.contains("helmet")
                || id.contains("chestplate")
                || id.contains("leggings")
                || id.contains("boots")
                || item == Items.BOW
                || item == Items.SHIELD;
        }
        return switch (requestedTarget) {
            case "sword", "axe", "pickaxe", "shovel", "hoe", "bow", "shield",
                "helmet", "chestplate", "leggings", "boots" -> id.contains(requestedTarget) || id.equals(requestedTarget);
            case "armor" -> id.contains("helmet") || id.contains("chestplate") || id.contains("leggings") || id.contains("boots");
            default -> id.contains(requestedTarget);
        };
    }

    private EquipmentSlot preferredEquipmentSlot(Item item) {
        String id = itemId(item);
        if (id.contains("helmet")) {
            return EquipmentSlot.HEAD;
        }
        if (id.contains("chestplate")) {
            return EquipmentSlot.CHEST;
        }
        if (id.contains("leggings")) {
            return EquipmentSlot.LEGS;
        }
        if (id.contains("boots")) {
            return EquipmentSlot.FEET;
        }
        if (item == Items.SHIELD) {
            return EquipmentSlot.OFFHAND;
        }
        return EquipmentSlot.MAINHAND;
    }

    private Optional<ItemStack> craftTorchRecipe() {
        if (!consumeExact(Items.COAL, 1) && !consumeExact(Items.CHARCOAL, 1)) {
            return Optional.empty();
        }
        if (!consumeByMatcher(item -> itemId(item).contains("stick"), 1).isPresent()) {
            returnStack(new ItemStack(Items.COAL));
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.TORCH, 4));
    }

    private Optional<ItemStack> craftChestRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("planks"), 8).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.CHEST));
    }

    private Optional<ItemStack> craftFurnaceRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("cobblestone") || itemId(item).contains("stone"), 8).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.FURNACE));
    }

    private Optional<ItemStack> craftBreadRecipe() {
        if (!consumeExact(Items.WHEAT, 3)) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.BREAD));
    }

    private Optional<ItemStack> craftStickRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("planks"), 2).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.STICK, 4));
    }

    private Optional<ItemStack> craftLadderRecipe() {
        if (!consumeExact(Items.STICK, 7)) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.LADDER, 3));
    }

    private Optional<ItemStack> craftPlanksRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("log") || itemId(item).contains("wood"), 1).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.OAK_PLANKS, 4));
    }

    private Optional<ItemStack> craftCraftingTableRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("planks"), 4).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.CRAFTING_TABLE));
    }

    private Optional<ItemStack> craftFenceRecipe() {
        if (!consumeExact(Items.STICK, 4)) {
            return Optional.empty();
        }
        if (!consumeByMatcher(item -> itemId(item).contains("planks"), 2).isPresent()) {
            returnStack(new ItemStack(Items.STICK, 4));
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.OAK_FENCE, 3));
    }

    private Optional<ItemStack> craftSlabRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("planks"), 3).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.OAK_SLAB, 6));
    }

    private Optional<ItemStack> craftWoodenPickaxeRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("planks"), 3).isPresent()) {
            return Optional.empty();
        }
        if (!consumeExact(Items.STICK, 2)) {
            returnStack(new ItemStack(Items.OAK_PLANKS, 3));
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.WOODEN_PICKAXE));
    }

    private Optional<ItemStack> craftIronPickaxeRecipe() {
        if (!consumeExact(Items.IRON_INGOT, 3)) {
            return Optional.empty();
        }
        if (!consumeExact(Items.STICK, 2)) {
            returnStack(new ItemStack(Items.IRON_INGOT, 3));
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.IRON_PICKAXE));
    }

    private Optional<ItemStack> craftDiamondSwordRecipe() {
        if (!consumeExact(Items.DIAMOND, 2)) {
            return Optional.empty();
        }
        if (!consumeExact(Items.STICK, 1)) {
            returnStack(new ItemStack(Items.DIAMOND, 2));
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.DIAMOND_SWORD));
    }

    private Optional<ItemStack> craftIronChestplateRecipe() {
        if (!consumeExact(Items.IRON_INGOT, 8)) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.IRON_CHESTPLATE));
    }

    private Optional<ItemStack> craftBucketRecipe() {
        if (!consumeExact(Items.IRON_INGOT, 3)) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.BUCKET));
    }

    private Optional<ItemStack> craftBedRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("wool"), 3).isPresent()) {
            return Optional.empty();
        }
        if (!consumeByMatcher(item -> itemId(item).contains("planks"), 3).isPresent()) {
            returnStack(new ItemStack(Items.WHITE_WOOL, 3));
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.WHITE_BED));
    }

    private Optional<ItemStack> craftDoorRecipe() {
        if (!consumeByMatcher(item -> itemId(item).contains("planks"), 6).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(Items.OAK_DOOR, 3));
    }

    private boolean consumeExact(Item item, int amount) {
        int available = this.storedItems.getOrDefault(item, 0);
        if (available < amount) {
            return false;
        }
        decrement(item, amount);
        return true;
    }

    private Optional<ItemStack> consumeAny(int amount, Item... candidates) {
        for (Item candidate : candidates) {
            if (consumeExact(candidate, amount)) {
                return Optional.of(new ItemStack(candidate, amount));
            }
        }
        return Optional.empty();
    }

    private Optional<ItemStack> consumeByMatcher(Predicate<Item> matcher, int amount) {
        for (Item item : List.copyOf(this.storedItems.keySet())) {
            if (!matcher.test(item)) {
                continue;
            }
            int available = this.storedItems.getOrDefault(item, 0);
            if (available < amount) {
                continue;
            }
            decrement(item, amount);
            return Optional.of(new ItemStack(item, amount));
        }
        return Optional.empty();
    }

    private Optional<PlantingCrop> plantingCropFor(Item item) {
        if (item == Items.WHEAT_SEEDS) {
            return Optional.of(new PlantingCrop(Blocks.WHEAT.getDefaultState(), "wheat"));
        }
        if (item == Items.CARROT) {
            return Optional.of(new PlantingCrop(Blocks.CARROTS.getDefaultState(), "carrot"));
        }
        if (item == Items.POTATO) {
            return Optional.of(new PlantingCrop(Blocks.POTATOES.getDefaultState(), "potato"));
        }
        if (item == Items.BEETROOT_SEEDS) {
            return Optional.of(new PlantingCrop(Blocks.BEETROOTS.getDefaultState(), "beetroot"));
        }
        return Optional.empty();
    }

    private boolean matchesPlantingTarget(String cropType, String requestedTarget) {
        if (requestedTarget.isBlank() || requestedTarget.equals("all") || requestedTarget.equals("crop") || requestedTarget.equals("seed")) {
            return true;
        }
        return requestedTarget.equals(cropType)
            || ("wheat".equals(cropType) && requestedTarget.equals("wheat_seed"))
            || ("beetroot".equals(cropType) && requestedTarget.equals("beetroot_seed"));
    }

    private String normalizeJukeboxTarget(String requestedTarget) {
        if (requestedTarget == null) {
            return "";
        }
        return requestedTarget.toLowerCase(Locale.ROOT)
            .replace("minecraft:", "")
            .replaceAll("[^a-z0-9_ ]", " ")
            .replaceAll("\s+", " ")
            .trim();
    }

    private String normalizeCraftRecipeTarget(String requestedTarget) {
        String normalized = normalizeTarget(requestedTarget);
        if (normalized.equals("pickaxe")) {
            return "wooden_pickaxe";
        }
        if (normalized.equals("iron_pickaxe")) {
            return "iron_pickaxe";
        }
        if (normalized.equals("sword")) {
            return "diamond_sword";
        }
        if (normalized.equals("diamond_sword")) {
            return "diamond_sword";
        }
        if (normalized.equals("armor") || normalized.equals("iron_chestplate") || normalized.equals("chestplate")) {
            return "iron_chestplate";
        }
        if (normalized.equals("bucket")) {
            return "bucket";
        }
        if (normalized.equals("white_bed") || normalized.equals("bed")) {
            return "white_bed";
        }
        if (normalized.equals("oak_door") || normalized.equals("door")) {
            return "oak_door";
        }
        if (normalized.equals("torch")) {
            return "torch";
        }
        if (normalized.equals("chest") || normalized.equals("box")) {
            return "chest";
        }
        if (normalized.equals("furnace")) {
            return "furnace";
        }
        if (normalized.equals("bread")) {
            return "bread";
        }
        if (normalized.equals("stick")) {
            return "stick";
        }
        if (normalized.equals("ladder")) {
            return "ladder";
        }
        if (normalized.equals("planks")) {
            return "planks";
        }
        if (normalized.equals("crafting_table") || normalized.equals("workbench") || normalized.equals("table")) {
            return "crafting_table";
        }
        if (normalized.equals("fence")) {
            return "fence";
        }
        if (normalized.equals("slab")) {
            return "slab";
        }
        return normalized;
    }

    private int matchingInventoryCount(String target) {
        String normalizedTarget = normalizeTarget(target);
        return this.storedItems.entrySet().stream()
            .filter(entry -> matchesTarget(entry.getKey(), normalizedTarget))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    private void addMissingMaterial(Map<String, Integer> missing, String itemId, int deficit) {
        if (itemId == null || itemId.isBlank() || deficit <= 0) {
            return;
        }
        missing.put(itemId, deficit);
    }

    private String buildingMaterialTarget(BlockState state) {
        if (state == null || state.isAir()) {
            return "";
        }
        String id = state.getBlock().asItem() == Items.AIR
            ? ""
            : itemId(state.getBlock().asItem());
        if (id.isBlank()) {
            return "";
        }
        if (id.contains("planks")) {
            return "planks";
        }
        if (id.contains("cobblestone")) {
            return "cobblestone";
        }
        if (id.contains("sandstone")) {
            return "sandstone";
        }
        if (id.contains("glass")) {
            return "glass";
        }
        return id;
    }
    private String normalizeTarget(String requestedTarget) {
        if (requestedTarget == null) {
            return "";
        }
        String normalized = requestedTarget.toLowerCase(Locale.ROOT).trim();
        if (normalized.isBlank()) {
            return "";
        }

        normalized = normalized
            .replace("minecraft:", "")
            .replace("all", "all")
            .replace("\ubaa8\ub450", "all")
            .replace("\ub2e4", "all")
            .replace("\ub4e4\uace0\uc788\ub294", "carried")
            .replace("\ub4e4\uace0 \uc788\ub294", "carried")
            .replace("\uc18c\uc9c0", "carried")
            .replace("\uc18c\uc9c0\ud55c", "carried")
            .replace("\ub098\ubb34", "wood")
            .replace("\ubaa9\uc7ac", "wood")
            .replace("\ud50c\ub7ad\ud06c", "planks")
            .replace("\uad11\uc11d", "ore")
            .replace("\ub3cc", "stone")
            .replace("\uc870\uc57d\ub3cc", "cobblestone")
            .replace("\ubaa8\ub798", "sand")
            .replace("\ud759", "dirt")
            .replace("\uc74c\uc2dd", "food")
            .replace("\uc720\ub9ac", "glass")
            .replace("\uace0\uae30", "meat")
            .replace("\ud654\uc0b4", "arrow")
            .replace("\uc528\uc557", "seed")
            .replace("\ucca0", "iron")
            .replace("\uc11d\ud0c4", "coal")
            .replace("\ud69f\ubd88", "torch")
            .replace("\uc0c1\uc790", "chest")
            .replace("\ube75", "bread")
            .replace("\ub9c9\ub300\uae30", "stick")
            .replace("\uc0ac\ub2e4\ub9ac", "ladder")
            .replace("\uc791\uc5c5\ub300", "crafting_table")
            .replace("\uc6b8\ud0c0\ub9ac", "fence")
            .replace("\ubc18\ube14\ub85d", "slab")
            .replace("\uac80", "sword")
            .replace("\ub3c4\ub07c", "axe")
            .replace("\uace1\uad2d\uc774", "pickaxe")
            .replace("\uc0fd", "shovel")
            .replace("\uad2d\uc774", "hoe")
            .replace("\ud65c", "bow")
            .replace("\ubc29\ud328", "shield")
            .replace("\ud22c\uad6c", "helmet")
            .replace("\ud749\uac11", "chestplate")
            .replace("\uac01\ubc18", "leggings")
            .replace("\ubd80\uce20", "boots")
            .replace("\uac11\uc637", "armor")
            .replace("\uc880", " ")
            .replace("\ub9cc", " ")
            .replace("\ub9cc\ud07c", " ")
            .replace("\ub9cc \uaebc\ub0b4", " ")
            .replace("\ub9cc \uc918", " ")
            .replace("\ub9cc \uac74\ub124", " ");

        normalized = normalized.replaceAll("[^a-z0-9_ ]", " ").replaceAll("\\s+", " ").trim();
        return normalized;
    }

    private String itemId(Item item) {
        return Registries.ITEM.getId(item).getPath();
    }

    private static int pickaxeTier(Item item) {
        if (item == Items.WOODEN_PICKAXE || item == Items.GOLDEN_PICKAXE) {
            return 1;
        }
        if (item == Items.STONE_PICKAXE) {
            return 2;
        }
        if (item == Items.IRON_PICKAXE) {
            return 3;
        }
        if (item == Items.DIAMOND_PICKAXE || item == Items.NETHERITE_PICKAXE) {
            return 4;
        }
        return 0;
    }

    private int normalizeRequestedAmount(int requestedAmount) {
        return requestedAmount > 0 ? requestedAmount : Integer.MAX_VALUE;
    }

    private boolean isRareMaterial(Item item) {
        return item == Items.DIAMOND
            || item == Items.EMERALD
            || item == Items.IRON_INGOT
            || item == Items.GOLD_INGOT
            || item == Items.DIAMOND_PICKAXE
            || item == Items.IRON_PICKAXE
            || item == Items.IRON_SWORD
            || item == Items.SHIELD;
    }

    private boolean isBulkMaterial(Item item) {
        String id = itemId(item);
        return id.contains("log")
            || id.contains("wood")
            || id.contains("stem")
            || id.contains("hyphae")
            || id.contains("stone")
            || id.contains("cobblestone")
            || id.contains("deepslate")
            || id.contains("dirt")
            || id.contains("sand")
            || id.contains("gravel")
            || id.contains("planks");
    }

    private boolean isJukeboxDisc(Item item) {
        return new ItemStack(item).contains(DataComponentTypes.JUKEBOX_PLAYABLE);
    }

    private int breedingFoodScoreForType(String animalType) {
        return this.storedItems.entrySet().stream()
            .filter(entry -> matchesAnimalBreedingFood(animalType, entry.getKey()))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    private boolean matchesAnimalBreedingFood(String animalType, Item item) {
        return switch (animalType) {
            case "cow", "sheep" -> item == Items.WHEAT;
            case "pig" -> item == Items.CARROT || item == Items.POTATO || item == Items.BEETROOT;
            case "chicken" -> item == Items.WHEAT_SEEDS || item == Items.BEETROOT_SEEDS || item == Items.PUMPKIN_SEEDS || item == Items.MELON_SEEDS || item == Items.TORCHFLOWER_SEEDS;
            case "rabbit" -> item == Items.CARROT || item == Items.DANDELION;
            default -> false;
        };
    }

    private int plantingInventoryScore(String cropType) {
        return this.storedItems.entrySet().stream()
            .filter(entry -> plantingCropFor(entry.getKey()).map(crop -> cropType.equals(crop.cropType())).orElse(false))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    // ── Static test-visible utility methods ─────────────────────────────────

    public static boolean isAlmostFullForTest(int freeSlots) {
        return freeSlots <= 2;
    }

    public static boolean isInventoryPressured(int freeSlots, int totalSlots) {
        if (totalSlots <= 0) {
            return false;
        }
        double ratio = (double) freeSlots / totalSlots;
        return ratio <= 0.2D;
    }

    public static boolean isInventoryPressureRelieved(int freeSlots, int totalSlots) {
        if (totalSlots <= 0) {
            return false;
        }
        double ratio = (double) freeSlots / totalSlots;
        return ratio > 0.2D;
    }

    public static boolean shouldDiscardForTest(String itemId, int count) {
        String normalized = itemId == null ? "" : itemId.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Integer> entry : DISCARD_THRESHOLDS.entrySet()) {
            if (normalized.contains(entry.getKey())) {
                return count >= entry.getValue();
            }
        }
        return false;
    }

    public static String checkInventoryFullForTest(int freeSlots, boolean hasNearbyContainer) {
        if (!isAlmostFullForTest(freeSlots)) {
            return "dig:inventory_ok";
        }
        return hasNearbyContainer ? "dig:inventory_full:container" : "dig:inventory_full";
    }

    public static String preferredPickaxeModeForTest(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return "efficiency";
        }
        String normalized = blockId.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("diamond") || normalized.contains("emerald")
            || normalized.contains("lapis") || normalized.contains("redstone")
            || normalized.contains("gold_ore") || normalized.contains("nether_quartz")) {
            return "fortune";
        }
        if (normalized.contains("glass") || normalized.contains("ice")
            || normalized.contains("glowstone") || normalized.contains("bookshelf")
            || normalized.contains("mushroom") || normalized.contains("cobweb")) {
            return "silk_touch";
        }
        return "efficiency";
    }

    public static double pickaxeSelectionScoreForTest(String blockId, int tier, boolean hasFortune, boolean hasSilkTouch, boolean hasEfficiency) {
        double score = tier * 10.0D;
        String preferred = preferredPickaxeModeForTest(blockId);
        if ("fortune".equals(preferred) && hasFortune) {
            score += 50.0D;
        } else if ("silk_touch".equals(preferred) && hasSilkTouch) {
            score += 50.0D;
        } else if ("efficiency".equals(preferred) && hasEfficiency) {
            score += 50.0D;
        }
        return score;
    }

    public static String bestToolForBlockForTest(String blockId) {
        return EquipmentManager.selectBestToolId(blockId);
    }

    private String classifyCategory(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return "misc";
        }
        String normalized = itemId.toLowerCase(Locale.ROOT);
        if (normalized.contains("sword")
            || normalized.contains("axe")
            || normalized.contains("pickaxe")
            || normalized.contains("shovel")
            || normalized.contains("bow")
            || normalized.contains("shield")
            || normalized.contains("helmet")
            || normalized.contains("chestplate")
            || normalized.contains("leggings")
            || normalized.contains("boots")) {
            return "combat";
        }
        if (normalized.contains("bread")
            || normalized.contains("beef")
            || normalized.contains("pork")
            || normalized.contains("chicken")
            || normalized.contains("mutton")
            || normalized.contains("rabbit")
            || normalized.contains("apple")
            || normalized.contains("carrot")
            || normalized.contains("potato")) {
            return "food";
        }
        if (normalized.contains("planks")
            || normalized.contains("log")
            || normalized.contains("cobblestone")
            || normalized.contains("stone")
            || normalized.contains("glass")
            || normalized.contains("sand")
            || normalized.contains("brick")) {
            return "build";
        }
        return "misc";
    }

    private int categoryPriority(String category) {
        if ("combat".equals(category)) {
            return 0;
        }
        if ("food".equals(category)) {
            return 1;
        }
        if ("build".equals(category)) {
            return 2;
        }
        return 3;
    }

    private List<ItemStack> stacksForItem(Item item, int count) {
        List<ItemStack> stacks = new ArrayList<>();
        int remaining = Math.max(0, count);
        while (remaining > 0) {
            int moved = Math.min(item.getMaxCount(), remaining);
            stacks.add(new ItemStack(item, moved));
            remaining -= moved;
        }
        return stacks;
    }

    // ── NBT serialization ────────────────────────────────────────────────────

    private static final String NBT_STORED_ITEMS_KEY = "StoredItems";
    private static final String NBT_ITEM_ID_KEY = "Id";
    private static final String NBT_ITEM_COUNT_KEY = "Count";

    public void writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (Map.Entry<Item, Integer> entry : this.storedItems.entrySet()) {
            NbtCompound itemNbt = new NbtCompound();
            itemNbt.putString(NBT_ITEM_ID_KEY, Registries.ITEM.getId(entry.getKey()).toString());
            itemNbt.putInt(NBT_ITEM_COUNT_KEY, entry.getValue());
            list.add(itemNbt);
        }
        nbt.put(NBT_STORED_ITEMS_KEY, list);
    }

    public void readNbt(NbtCompound nbt) {
        this.storedItems.clear();
        if (!nbt.contains(NBT_STORED_ITEMS_KEY)) {
            return;
        }
        NbtList list = nbt.getList(NBT_STORED_ITEMS_KEY, 10);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound itemNbt = list.getCompound(i);
            String id = itemNbt.getString(NBT_ITEM_ID_KEY);
            int count = itemNbt.getInt(NBT_ITEM_COUNT_KEY);
            if (id.isBlank() || count <= 0) {
                continue;
            }
            Identifier identifier = Identifier.tryParse(id);
            if (identifier == null || !Registries.ITEM.containsId(identifier)) {
                continue;
            }
            Item item = Registries.ITEM.get(identifier);
            if (item != Items.AIR) {
                this.storedItems.put(item, count);
            }
        }
    }
}
