package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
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
import net.minecraft.util.math.BlockPos;

public final class InventoryTaskController {
    private final InventoryController inventoryController;

    public InventoryTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void tick(CompanionEntity companion) {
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
            AiCompanionMod.LOGGER.info(
                "Inventory result: nothing to deliver target={}",
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
            );
        }

        clear(companion);
    }

    private void handleStoreInContainer(CompanionEntity companion) {
        BlockPos containerPos = findNearbyContainer(companion, companion.getBehaviorSettings().getRequestedInventoryContainerType());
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
                "Wanted to store items, but no nearby chest or barrel was found",
                inventoryOutcomeKind("store_in_container", false, "Wanted to store items, but no nearby chest or barrel was found"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-no-container");
            AiCompanionMod.LOGGER.info("Inventory result: no nearby container for store action");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D, 1.0D);
            return;
        }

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
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Stored carried items in nearby container: " + containerPos.toShortString(),
                3,
                companion.getWorld().getTime(),
                containerPos
            );
            companion.getMemorySystem().recordActionOutcome("inventory_store_container", true, companion.getWorld().getTime(), containerPos, "Stored carried items in container");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Stored carried items in container",
                inventoryOutcomeKind("store_in_container", true, "Stored carried items in container"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:container-store");
            AiCompanionMod.LOGGER.info(
                "Inventory result: stored items in container={}, target={}",
                containerPos.toShortString(),
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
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
                "Nearby container rejected carried items",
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
        BlockPos containerPos = findNearbyContainer(companion, companion.getBehaviorSettings().getRequestedInventoryContainerType());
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
                "Wanted to retrieve items, but no nearby chest or barrel was found",
                inventoryOutcomeKind("retrieve_from_container", false, "Wanted to retrieve items, but no nearby chest or barrel was found"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:failed-no-container");
            AiCompanionMod.LOGGER.info("Inventory result: no nearby container for retrieve action");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D, 1.0D);
            return;
        }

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
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Retrieved items from nearby container: " + containerPos.toShortString(),
                3,
                companion.getWorld().getTime(),
                containerPos
            );
            companion.getMemorySystem().recordActionOutcome("inventory_retrieve_container", true, companion.getWorld().getTime(), containerPos, "Retrieved items from container");
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                "Retrieved items from container",
                inventoryOutcomeKind("retrieve_from_container", true, "Retrieved items from container"),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:container-retrieve");
            AiCompanionMod.LOGGER.info(
                "Inventory result: retrieved items from container={}, target={}",
                containerPos.toShortString(),
                blankToDash(companion.getBehaviorSettings().getRequestedInventoryTarget())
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
        this.inventoryController.extractEquipment(companion.getBehaviorSettings().getRequestedInventoryTarget()).ifPresentOrElse(equipped -> {
            if (!companion.getEquippedStack(equipped.slot()).isEmpty()) {
                this.inventoryController.add(companion.getEquippedStack(equipped.slot()).copy());
            }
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
            AiCompanionMod.LOGGER.info("Inventory result: nothing to sort");
        }
        clear(companion);
    }

    private BlockPos findNearbyContainer(CompanionEntity companion, String preferredType) {
        BlockPos center = companion.getBlockPos();
        BlockPos fallback = null;
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            if (isKnownFailedContainer(companion, pos)) {
                continue;
            }
            BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
            boolean isChest = blockEntity instanceof ChestBlockEntity;
            boolean isBarrel = blockEntity instanceof BarrelBlockEntity;
            if (!isChest && !isBarrel) {
                continue;
            }
            if (fallback == null) {
                fallback = pos.toImmutable();
            }
            if (preferredType == null || preferredType.isBlank()) {
                return pos.toImmutable();
            }
            if ("chest".equals(preferredType) && isChest) {
                return pos.toImmutable();
            }
            if ("barrel".equals(preferredType) && isBarrel) {
                return pos.toImmutable();
            }
        }
        return fallback;
    }

    private void rememberFailedContainer(CompanionEntity companion, BlockPos containerPos, String label) {
        companion.getMemorySystem().rememberPointOfInterest("failed_container", label, containerPos, companion.getWorld().getTime());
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
        companion.getBehaviorSettings().setActiveRuntimeDestinationBaselineSummary("");
        companion.getBehaviorSettings().setCurrentDirective(postTaskDirective(companion));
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
}








