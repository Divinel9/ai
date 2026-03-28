package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.InventoryDeltaAnalyzer;
import dev.aicompanion.mod.memory.MemoryEventType;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.Optional;

public final class InventoryTaskController {
    private static final int CONTAINER_SCAN_RADIUS = 4;

    private final InventoryController inventoryController;
    private final AutoRestockController autoRestockController = new AutoRestockController();
    private final InventorySubsystemIntegrator inventorySubIntegrator = new InventorySubsystemIntegrator();

    public InventoryTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void tick(CompanionEntity companion) {
        // V2 guard: gather controllers must not run independent behavior when SkillExecutorV2 is active
        if (companion != null && companion.getBrainV2() != null) return;
        try {
            long currentTick = companion.getWorld() != null ? companion.getWorld().getTime() : 0L;
            this.inventorySubIntegrator.tick(companion, currentTick);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[InventoryTaskController] Swallowed exception", ignored);
        }
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.INVENTORY_ASSIST) {
            return;
        }

        String action = companion.getBehaviorSettings().getRequestedInventoryAction();
        if ("deliver_to_player".equals(action)) {
            handleDeliverToPlayer(companion);
            return;
        }
        if ("store_in_container".equals(action)) {
            handleStoreInContainer(companion);
            return;
        }
        if ("retrieve_from_container".equals(action)) {
            handleRetrieveFromContainer(companion);
            return;
        }
        if ("take_from_player".equals(action)) {
            handleTakeFromPlayer(companion);
            return;
        }
        if ("equip_item".equals(action)) {
            handleEquipItem(companion);
            return;
        }
        if ("drop_items".equals(action)) {
            handleDropItems(companion);
            return;
        }
        if ("sort_inventory".equals(action)) {
            handleSortInventory(companion);
            return;
        }
        clear(companion);
    }

    private void handleDeliverToPlayer(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return;
        }

        if (companion.squaredDistanceTo(owner) > 9.0D) {
            companion.getNavigation().startMovingTo(owner, 1.05D);
            return;
        }

        companion.swingHand(Hand.MAIN_HAND);
        String destinationBefore = InventoryDeltaAnalyzer.summarizeInventory(owner.getInventory());
        companion.getBehaviorSettings().setActiveRuntimeDestinationBaselineSummary(destinationBefore);
        boolean moved = this.inventoryController.deliverMatchingToOwner(
            owner,
            companion.getBehaviorSettings().getRequestedInventoryTarget(),
            companion.getBehaviorSettings().getRequestedInventoryAmount()
        );
        recordDestinationDelta(companion, "owner", destinationBefore, InventoryDeltaAnalyzer.summarizeInventory(owner.getInventory()));
        if (moved) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Delivered stored items to the owner: " + this.inventoryController.summary(),
                3,
                companion.getWorld().getTime(),
                owner.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome("inventory_store_owner", true, companion.getWorld().getTime(), owner.getBlockPos(), "Delivered carried items to owner");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Delivered carried items to owner",
                inventoryOutcomeKind("deliver_to_player", true, "Delivered carried items to owner"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:owner-handoff");
            reportOwner(companion, "inventory.give", "여기.");
            AiCompanionMod.LOGGER.info(
                "Inventory result: delivered items to owner={}, target={}",
                owner.getName().getString(),
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
        } else {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Tried to deliver stored items, but nothing matching was available",
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome("inventory_store_owner", false, companion.getWorld().getTime(), companion.getBlockPos(), "Owner handoff found no matching items");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "Owner handoff found no matching items",
                inventoryOutcomeKind("deliver_to_player", false, "Owner handoff found no matching items"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-owner-handoff");
            companion.getMemorySystem().setActionCooldown("inventory_store_owner", companion.getWorld().getTime() + 120L);
            reportOwner(companion, "inventory.nothing_to_give", "줄 게 없어.");
            AiCompanionMod.LOGGER.info(
                "Inventory result: nothing to deliver target={}",
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
        }

        clear(companion);
    }

    private void handleStoreInContainer(CompanionEntity companion) {
        BlockPos containerPos = findNearbyContainer(
            companion,
            companion.getBehaviorSettings().getRequestedInventoryContainerType(),
            companion.getBehaviorSettings().getRequestedInventoryStorageCategory(),
            companion.getBehaviorSettings().getRequestedInventoryStorageTarget()
        );
        if (containerPos == null) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Wanted to store items, but no nearby chest or barrel was found",
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            rememberFailedContainer(companion, companion.getBlockPos(), "missing nearby container");
            companion.getMemorySystem().setActionCooldown("inventory_store_container", companion.getWorld().getTime() + 120L);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "Wanted to store items, but no nearby chest or barrel was found for " + storageRequestSummary(companion),
                inventoryOutcomeKind("store_in_container", false, "Wanted to store items, but no nearby chest or barrel was found"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-no-container");
            reportOwner(companion, "storage.container_not_found", "상자가 안 보여.");
            AiCompanionMod.LOGGER.info("Inventory result: no nearby container for store action");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D, 1.0D);
            return;
        }

        companion.swingHand(Hand.MAIN_HAND);
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(containerPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            rememberFailedContainer(companion, containerPos, "stale container");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "Stale container state blocked storage",
                inventoryOutcomeKind("store_in_container", false, "Stale container state blocked storage"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-stale-container");
            clear(companion);
            return;
        }

        String destinationBefore = InventoryDeltaAnalyzer.summarizeInventory(inventory);
        companion.getBehaviorSettings().setActiveRuntimeDestinationBaselineSummary(destinationBefore);
        boolean moved = this.inventoryController.storeMatchingInInventory(
            inventory,
            companion.getBehaviorSettings().getRequestedInventoryTarget(),
            companion.getBehaviorSettings().getRequestedInventoryAmount()
        );
        recordDestinationDelta(companion, "container", destinationBefore, InventoryDeltaAnalyzer.summarizeInventory(inventory));
        if (moved) {
            rememberContainerCategory(companion, containerPos);
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Stored carried items in nearby container: " + formatPos(containerPos) + " for " + storageRequestSummary(companion),
                3,
                companion.getWorld().getTime(),
                containerPos
            );
            companion.getMemorySystem().recordActionOutcome("inventory_store_container", true, companion.getWorld().getTime(), containerPos, "Stored carried items in container");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Stored carried items in container for " + storageRequestSummary(companion),
                inventoryOutcomeKind("store_in_container", true, "Stored carried items in container"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:container-store");
            reportOwner(companion, "storage.stored", "상자에 넣었어.");
            AiCompanionMod.LOGGER.info(
                "Inventory result: stored items in container={}, target={}, storage={}",
                formatPos(containerPos),
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget()),
                storageRequestSummary(companion)
            );
        } else {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Tried to store carried items, but nothing matching could be inserted",
                2,
                companion.getWorld().getTime(),
                containerPos
            );
            rememberFailedContainer(companion, containerPos, "container full or blocked");
            companion.getMemorySystem().recordActionOutcome("inventory_store_container", false, companion.getWorld().getTime(), containerPos, "Nearby container rejected carried items");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "Nearby container rejected carried items for " + storageRequestSummary(companion),
                inventoryOutcomeKind("store_in_container", false, "Nearby container rejected carried items"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-container-store");
            companion.getMemorySystem().setActionCooldown("inventory_store_container", companion.getWorld().getTime() + 120L);
            AiCompanionMod.LOGGER.info(
                "Inventory result: nothing inserted target={}",
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
        }

        clear(companion);
    }

    private void handleRetrieveFromContainer(CompanionEntity companion) {
        BlockPos containerPos = findNearbyContainer(
            companion,
            companion.getBehaviorSettings().getRequestedInventoryContainerType(),
            companion.getBehaviorSettings().getRequestedInventoryStorageCategory(),
            companion.getBehaviorSettings().getRequestedInventoryStorageTarget()
        );
        if (containerPos == null) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Wanted to retrieve items, but no nearby chest or barrel was found",
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            rememberFailedContainer(companion, companion.getBlockPos(), "missing nearby container");
            companion.getMemorySystem().setActionCooldown("inventory_retrieve_container", companion.getWorld().getTime() + 120L);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "Wanted to retrieve items, but no nearby chest or barrel was found for " + storageRequestSummary(companion),
                inventoryOutcomeKind("retrieve_from_container", false, "Wanted to retrieve items, but no nearby chest or barrel was found"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-no-container");
            reportOwner(companion, "storage.container_not_found", "상자가 안 보여.");
            AiCompanionMod.LOGGER.info("Inventory result: no nearby container for retrieve action");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D, 1.0D);
            return;
        }

        companion.swingHand(Hand.MAIN_HAND);
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(containerPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            rememberFailedContainer(companion, containerPos, "stale container");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "Stale container state blocked retrieval",
                inventoryOutcomeKind("retrieve_from_container", false, "Stale container state blocked retrieval"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-stale-container");
            clear(companion);
            return;
        }

        String destinationBefore = InventoryDeltaAnalyzer.summarizeInventory(inventory);
        companion.getBehaviorSettings().setActiveRuntimeDestinationBaselineSummary(destinationBefore);
        boolean moved = this.inventoryController.retrieveMatchingFromInventory(
            inventory,
            companion.getBehaviorSettings().getRequestedInventoryTarget(),
            companion.getBehaviorSettings().getRequestedInventoryAmount()
        );
        recordDestinationDelta(companion, "container", destinationBefore, InventoryDeltaAnalyzer.summarizeInventory(inventory));
        if (moved) {
            rememberContainerCategory(companion, containerPos);
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Retrieved items from nearby container: " + formatPos(containerPos) + " for " + storageRequestSummary(companion),
                3,
                companion.getWorld().getTime(),
                containerPos
            );
            companion.getMemorySystem().recordActionOutcome("inventory_retrieve_container", true, companion.getWorld().getTime(), containerPos, "Retrieved items from container");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Retrieved items from container for " + storageRequestSummary(companion),
                inventoryOutcomeKind("retrieve_from_container", true, "Retrieved items from container"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:container-retrieve");
            reportOwner(companion, "storage.retrieved", "상자에서 꺼냈어.");
            AiCompanionMod.LOGGER.info(
                "Inventory result: retrieved items from container={}, target={}, storage={}",
                formatPos(containerPos),
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget()),
                storageRequestSummary(companion)
            );
        } else {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Tried to retrieve items, but nothing matching was found",
                2,
                companion.getWorld().getTime(),
                containerPos
            );
            rememberFailedContainer(companion, containerPos, "container empty or blocked");
            companion.getMemorySystem().recordActionOutcome("inventory_retrieve_container", false, companion.getWorld().getTime(), containerPos, "No matching items retrieved from nearby container");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "No matching items retrieved from nearby container",
                inventoryOutcomeKind("retrieve_from_container", false, "No matching items retrieved from nearby container"),
                companion.getWorld().getTime()
            );
            companion.getMemorySystem().setActionCooldown("inventory_retrieve_container", companion.getWorld().getTime() + 120L);
            AiCompanionMod.LOGGER.info(
                "Inventory result: nothing retrieved target={}",
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
        }

        clear(companion);
    }

    private void handleTakeFromPlayer(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return;
        }

        if (companion.squaredDistanceTo(owner) > 9.0D) {
            companion.getNavigation().startMovingTo(owner, 1.05D);
            return;
        }

        String destinationBefore = InventoryDeltaAnalyzer.summarizeInventory(owner.getInventory());
        companion.getBehaviorSettings().setActiveRuntimeDestinationBaselineSummary(destinationBefore);
        boolean moved = this.inventoryController.takeMatchingFromOwner(
            owner,
            companion.getBehaviorSettings().getRequestedInventoryTarget(),
            companion.getBehaviorSettings().getRequestedInventoryAmount()
        );
        recordDestinationDelta(companion, "owner", destinationBefore, InventoryDeltaAnalyzer.summarizeInventory(owner.getInventory()));
        if (moved) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Took matching items from the owner inventory",
                3,
                companion.getWorld().getTime(),
                owner.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome("inventory_take_owner", true, companion.getWorld().getTime(), owner.getBlockPos(), "Took matching items from owner");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Took matching items from owner",
                inventoryOutcomeKind("take_from_player", true, "Took matching items from owner"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:take-owner");
            AiCompanionMod.LOGGER.info(
                "Inventory result: took items from owner={}, target={}",
                owner.getName().getString(),
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
        } else {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Tried to take items from the owner, but nothing matching was available",
                2,
                companion.getWorld().getTime(),
                owner.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome("inventory_take_owner", false, companion.getWorld().getTime(), owner.getBlockPos(), "Owner transfer offered no matching items");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "Owner transfer offered no matching items",
                inventoryOutcomeKind("take_from_player", false, "Owner transfer offered no matching items"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-take-owner");
            companion.getMemorySystem().setActionCooldown("inventory_take_owner", companion.getWorld().getTime() + 120L);
            AiCompanionMod.LOGGER.info(
                "Inventory result: nothing taken from owner target={}",
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
        }

        clear(companion);
    }

    private void handleEquipItem(CompanionEntity companion) {
        String requestedTarget = companion.getBehaviorSettings().getRequestedInventoryTarget();
        if ("armor".equals(requestedTarget)) {
            handleEquipArmorLoadout(companion);
            return;
        }
        this.inventoryController.extractEquipment(requestedTarget).ifPresentOrElse(equipped -> {
            if (!companion.getEquippedStack(equipped.slot()).isEmpty()) {
                this.inventoryController.add(companion.getEquippedStack(equipped.slot()).copy());
            }
            companion.swingHand(Hand.MAIN_HAND);
            companion.equipStack(equipped.slot(), equipped.stack());
            ItemStack equippedStack = companion.getEquippedStack(equipped.slot());
            if (!verifyEquippedItem(equippedStack, equipped.stack())) {
                companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                    false,
                    "Requested carried equipment did not verify after equip attempt",
                    inventoryOutcomeKind("equip_item", false, "Requested carried equipment did not verify after equip attempt"),
                    companion.getWorld().getTime()
                );
                companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-equip");
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    "Tried to equip an item, but the equipped state did not verify",
                    2,
                    companion.getWorld().getTime(),
                    companion.getBlockPos()
                );
                AiCompanionMod.LOGGER.info(
                    "Inventory result: equip verification failed slot={}, target={}",
                    equipped.slot().getName(),
                    blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
                );
                clear(companion);
                return;
            }
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Equipped a requested item from carried inventory",
                3,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome("inventory_equip", true, companion.getWorld().getTime(), companion.getBlockPos(), "Equipped requested carried item");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Equipped requested carried item",
                inventoryOutcomeKind("equip_item", true, "Equipped requested carried item"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:equip");
            reportOwner(companion, "inventory.equipped", "장착했어.");
            AiCompanionMod.LOGGER.info(
                "Inventory result: equipped slot={}, target={}",
                equipped.slot().getName(),
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
            clear(companion);
        }, () -> {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Tried to equip an item, but no matching carried equipment was available",
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome("inventory_equip", false, companion.getWorld().getTime(), companion.getBlockPos(), "No matching carried equipment was available");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "No matching carried equipment was available",
                inventoryOutcomeKind("equip_item", false, "No matching carried equipment was available"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-equip");
            reportOwner(
                companion,
                "inventory.item_not_found",
                "찾는 장비가 없어.",
                Map.of("item", blankToDash(requestedTarget))
            );
            AiCompanionMod.LOGGER.info(
                "Inventory result: nothing equipped target={}",
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
            clear(companion);
        });
    }

    private void handleDropItems(CompanionEntity companion) {
        java.util.List<ItemStack> stacks = this.inventoryController.extractMatchingStacks(
            companion.getBehaviorSettings().getRequestedInventoryTarget(),
            companion.getBehaviorSettings().getRequestedInventoryAmount()
        );
        if (stacks.isEmpty()) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Tried to drop items, but no matching carried items were available",
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            reportOwner(companion, "inventory.drop_what", "뭘 버릴지 모르겠어.");
            AiCompanionMod.LOGGER.info(
                "Inventory result: nothing dropped target={}",
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
            clear(companion);
            return;
        }

        for (ItemStack stack : stacks) {
            ItemEntity itemEntity = new ItemEntity(companion.getWorld(), companion.getX(), companion.getY(), companion.getZ(), stack);
            companion.getWorld().spawnEntity(itemEntity);
        }
        companion.swingHand(Hand.MAIN_HAND);
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Dropped matching carried items on the ground",
            3,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        AiCompanionMod.LOGGER.info(
            "Inventory result: dropped items target={}",
            blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
        );
        clear(companion);
    }

    private void handleSortInventory(CompanionEntity companion) {
        boolean sorted = this.inventoryController.sortStoredItems();
        companion.swingHand(Hand.MAIN_HAND);
        if (sorted) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Sorted the carried shared inventory pool",
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            AiCompanionMod.LOGGER.info("Inventory result: sorted carried inventory");
        } else {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Tried to sort the carried inventory, but nothing was stored",
                1,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            reportOwner(companion, "inventory.empty", "인벤이 비어있어.");
            AiCompanionMod.LOGGER.info("Inventory result: nothing to sort");
        }
        clear(companion);
    }

    private void handleEquipArmorLoadout(CompanionEntity companion) {
        long gameTime = companion.getWorld().getTime();
        int equippedCount = 0;
        for (String armorTarget : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
            Optional<InventoryController.EquippedItem> equipped = this.inventoryController.extractEquipment(armorTarget);
            if (equipped.isEmpty()) {
                continue;
            }
            InventoryController.EquippedItem piece = equipped.get();
            ItemStack currentlyEquipped = companion.getEquippedStack(piece.slot());
            if (!currentlyEquipped.isEmpty()) {
                this.inventoryController.add(currentlyEquipped.copy());
            }
            companion.swingHand(Hand.MAIN_HAND);
            companion.equipStack(piece.slot(), piece.stack());
            ItemStack actual = companion.getEquippedStack(piece.slot());
            if (!verifyEquippedItem(actual, piece.stack())) {
                this.inventoryController.returnStack(piece.stack());
                companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                    false,
                    "Armor equip verification failed for " + armorTarget,
                    inventoryOutcomeKind("equip_item", false, "Armor equip verification failed"),
                    gameTime
                );
                companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-armor-equip");
                clear(companion);
                return;
            }
            equippedCount++;
        }

        if (equippedCount <= 0) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Tried to equip armor, but no carried armor pieces were available",
                2,
                gameTime,
                companion.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome("inventory_equip", false, gameTime, companion.getBlockPos(), "No carried armor was available");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                "No carried armor was available",
                inventoryOutcomeKind("equip_item", false, "No carried armor was available"),
                gameTime
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-armor-equip");
            reportOwner(companion, "inventory.no_armor", "갑옷이 없어.");
            clear(companion);
            return;
        }

        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Equipped carried armor loadout pieces=" + equippedCount,
            3,
            gameTime,
            companion.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome("inventory_equip", true, gameTime, companion.getBlockPos(), "Equipped carried armor loadout");
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            true,
            "Equipped carried armor loadout pieces=" + equippedCount,
            inventoryOutcomeKind("equip_item", true, "Equipped carried armor loadout"),
            gameTime
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:equip-armor");
        reportOwner(companion, "inventory.equipped", "장착했어.");
        AiCompanionMod.LOGGER.info("Inventory result: equipped armor loadout pieces={}", equippedCount);
        clear(companion);
    }

    private BlockPos findNearbyContainer(CompanionEntity companion, String preferredType, String preferredCategory, String preferredTarget) {
        BlockPos requestedTarget = parseRequestedStorageTarget(preferredTarget);
        if (requestedTarget != null && isUsableContainer(companion, requestedTarget, preferredType)) {
            return requestedTarget.toImmutable();
        }
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (BlockPos pos : BlockPos.iterate(center.add(-CONTAINER_SCAN_RADIUS, -1, -CONTAINER_SCAN_RADIUS), center.add(CONTAINER_SCAN_RADIUS, 2, CONTAINER_SCAN_RADIUS))) {
            if (!isUsableContainer(companion, pos, preferredType)) {
                continue;
            }
            double score = containerScore(companion, pos.toImmutable(), preferredType, preferredCategory, requestedTarget);
            if (best == null || score > bestScore) {
                best = pos.toImmutable();
                bestScore = score;
            }
        }
        return best;
    }

    private void rememberFailedContainer(CompanionEntity companion, BlockPos containerPos, String label) {
        companion.getMemorySystem().rememberPointOfInterest("failed_container", label, containerPos, companion.getWorld().getTime());
    }

    private void rememberContainerCategory(CompanionEntity companion, BlockPos containerPos) {
        if (companion == null || containerPos == null) {
            return;
        }
        String category = companion.getBehaviorSettings().getRequestedInventoryStorageCategory();
        if (category == null || category.isBlank()) {
            return;
        }
        companion.getMemorySystem().rememberPointOfInterest("container", category, containerPos, companion.getWorld().getTime());
        companion.getMemorySystem().rememberChestCategory(containerPos, category, companion.getWorld().getTime());
    }

    private boolean isKnownFailedContainer(CompanionEntity companion, BlockPos pos) {
        long recentThreshold = companion.getWorld().getTime() - 1200L;
        return companion.getMemorySystem().snapshotPointsOfInterest().stream()
            .filter(poi -> "failed_container".equals(poi.kind()) && poi.lastSeenGameTime() >= recentThreshold)
            .anyMatch(poi -> poi.position().isWithinDistance(pos, 2.5D));
    }

    private void recordDestinationDelta(CompanionEntity companion, String destinationType, String beforeSummary, String afterSummary) {
        String target = companion.getBehaviorSettings().getRequestedInventoryTarget();
        InventoryDeltaAnalyzer.InventoryDelta delta = InventoryDeltaAnalyzer.compare(beforeSummary, afterSummary, target);
        companion.getBehaviorSettings().setLastRuntimeDestinationDeltaSummary(
            destinationType + ": " + delta.summary()
        );
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedInventoryAction("");
        companion.getBehaviorSettings().setRequestedInventoryTarget("");
        companion.getBehaviorSettings().setRequestedInventoryAmount(0);
        companion.getBehaviorSettings().setRequestedInventoryContainerType("");
        companion.getBehaviorSettings().setRequestedInventoryStorageCategory("");
        companion.getBehaviorSettings().setRequestedInventoryStorageReason("");
        companion.getBehaviorSettings().setRequestedInventoryStorageTarget("");
        companion.getBehaviorSettings().setActiveRuntimeDestinationBaselineSummary("");
        companion.getBehaviorSettings().setCurrentDirective(postTaskDirective(companion));
    }

    private boolean isUsableContainer(CompanionEntity companion, BlockPos pos, String preferredType) {
        if (companion == null || pos == null || isKnownFailedContainer(companion, pos)) {
            return false;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
        boolean isChest = blockEntity instanceof ChestBlockEntity;
        boolean isBarrel = blockEntity instanceof BarrelBlockEntity;
        if (!isChest && !isBarrel) {
            return false;
        }
        if (preferredType == null || preferredType.isBlank()) {
            return true;
        }
        return ("chest".equals(preferredType) && isChest) || ("barrel".equals(preferredType) && isBarrel);
    }

    private double containerScore(CompanionEntity companion, BlockPos pos, String preferredType, String preferredCategory, BlockPos requestedTarget) {
        double score = -Math.sqrt(companion.getBlockPos().getSquaredDistance(pos));
        if (requestedTarget != null && requestedTarget.equals(pos)) {
            score += 20.0D;
        }
        String rememberedCategory = companion.getMemorySystem().findChestCategory(pos).orElse("");
        if (!preferredCategory.isBlank() && preferredCategory.equals(rememberedCategory)) {
            score += 12.0D;
        }
        if (!preferredCategory.isBlank() && isContainerCategoryMatch(companion, pos, preferredCategory)) {
            score += 8.0D;
        }
        if ("barrel".equals(preferredType) || "chest".equals(preferredType)) {
            score += 2.0D;
        }
        return score;
    }

    private boolean isContainerCategoryMatch(CompanionEntity companion, BlockPos pos, String preferredCategory) {
        if (companion == null || pos == null || preferredCategory == null || preferredCategory.isBlank()) {
            return false;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
        if (!(blockEntity instanceof Inventory inventory)) {
            return false;
        }
        int matching = 0;
        int total = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            total += stack.getCount();
            if (preferredCategory.equals(classifyStorageCategory(stack))) {
                matching += stack.getCount();
            }
        }
        return total == 0 || matching >= Math.max(1, total / 2);
    }

    private String classifyStorageCategory(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        String itemId = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
        String normalized = itemId.toLowerCase(java.util.Locale.ROOT);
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
            || normalized.contains("potato")
            || normalized.contains("wheat")) {
            return "food";
        }
        if (normalized.contains("planks")
            || normalized.contains("log")
            || normalized.contains("cobblestone")
            || normalized.contains("stone")
            || normalized.contains("glass")
            || normalized.contains("sand")
            || normalized.contains("brick")
            || normalized.contains("barrel")
            || normalized.contains("chest")) {
            return "build";
        }
        return "misc";
    }

    private BlockPos parseRequestedStorageTarget(String target) {
        if (target == null || target.isBlank() || "-".equals(target)) {
            return null;
        }
        String[] parts = target.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new BlockPos(
                Integer.parseInt(parts[0].trim()),
                Integer.parseInt(parts[1].trim()),
                Integer.parseInt(parts[2].trim())
            );
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String storageRequestSummary(CompanionEntity companion) {
        return blankToDash(companion.getBehaviorSettings().getRequestedInventoryStorageCategory())
            + "/" + blankToDash(companion.getBehaviorSettings().getRequestedInventoryStorageReason())
            + "/" + blankToDash(companion.getBehaviorSettings().getRequestedInventoryStorageTarget());
    }

    private String formatPos(BlockPos pos) {
        if (pos == null) {
            return "-";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private CompanionDirective postTaskDirective(CompanionEntity companion) {
        return companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway());
    }

    static boolean verifyEquippedItem(ItemStack actual, ItemStack expected) {
        return verifyEquippedItem(actual != null && !actual.isEmpty(), actual != null && expected != null && ItemStack.areItemsAndComponentsEqual(actual, expected));
    }

    static boolean verifyEquippedItem(boolean hasActualStack, boolean matchesExpected) {
        return hasActualStack && matchesExpected;
    }

    static String inventoryOutcomeKind(String action, boolean success, String detail) {
        if (action == null || action.isBlank()) {
            return success ? "inventory_action_completed" : "inventory_action_failed";
        }
        if ("deliver_to_player".equals(action)) {
            return success ? "owner_delivery_completed" : "owner_delivery_no_matching_items";
        }
        if ("take_from_player".equals(action)) {
            return success ? "owner_transfer_received" : "owner_transfer_no_matching_items";
        }
        if ("equip_item".equals(action)) {
            String normalizedDetail = detail == null ? "" : detail.toLowerCase();
            if (success) {
                return "equipment_applied";
            }
            if (normalizedDetail.contains("did not verify")) {
                return "equipment_unverified";
            }
            return "equipment_not_found";
        }
        if ("store_in_container".equals(action) || "retrieve_from_container".equals(action)) {
            String normalizedDetail = detail == null ? "" : detail.toLowerCase();
            if ("store_in_container".equals(action)) {
                if (success) {
                    return "container_storage_completed";
                }
                if (normalizedDetail.contains("no nearby chest or barrel")) {
                    return "container_not_found";
                }
                if (normalizedDetail.contains("stale container")) {
                    return "container_state_invalid";
                }
                if (normalizedDetail.contains("rejected carried items")) {
                    return "container_rejected_items";
                }
                return "container_storage_failed";
            }
            if (success) {
                return "container_retrieval_completed";
            }
            if (normalizedDetail.contains("no nearby chest or barrel")) {
                return "container_not_found";
            }
            if (normalizedDetail.contains("stale container")) {
                return "container_state_invalid";
            }
            if (normalizedDetail.contains("no matching items retrieved")) {
                return "container_no_matching_items";
            }
            return "container_retrieval_failed";
        }
        return success ? "inventory_action_completed" : "inventory_action_failed";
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
}
