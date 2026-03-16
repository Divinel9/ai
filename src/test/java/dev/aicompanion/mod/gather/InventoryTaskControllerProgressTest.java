package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class InventoryTaskControllerProgressTest {
    @Test
    void verifiesEquippedItemFromRuntimeState() {
        assertTrue(InventoryTaskController.verifyEquippedItem(true, true));
        assertFalse(InventoryTaskController.verifyEquippedItem(false, true));
        assertFalse(InventoryTaskController.verifyEquippedItem(true, false));
    }

    @Test
    void derivesDeliverStoreAndRetrieveSpecificOutcomeKinds() {
        assertEquals("owner_delivery_completed", InventoryTaskController.inventoryOutcomeKind("deliver_to_player", true, "Delivered carried items to owner"));
        assertEquals("owner_delivery_no_matching_items", InventoryTaskController.inventoryOutcomeKind("deliver_to_player", false, "Owner handoff found no matching items"));
        assertEquals("owner_transfer_received", InventoryTaskController.inventoryOutcomeKind("take_from_player", true, "Took matching items from owner"));
        assertEquals("owner_transfer_no_matching_items", InventoryTaskController.inventoryOutcomeKind("take_from_player", false, "Owner transfer offered no matching items"));
        assertEquals("equipment_applied", InventoryTaskController.inventoryOutcomeKind("equip_item", true, "Equipped requested carried item"));
        assertEquals("equipment_not_found", InventoryTaskController.inventoryOutcomeKind("equip_item", false, "No matching carried equipment was available"));
        assertEquals("equipment_unverified", InventoryTaskController.inventoryOutcomeKind("equip_item", false, "Requested carried equipment did not verify after equip attempt"));
        assertEquals("container_storage_completed", InventoryTaskController.inventoryOutcomeKind("store_in_container", true, "Stored carried items in container"));
        assertEquals("container_not_found", InventoryTaskController.inventoryOutcomeKind("store_in_container", false, "Wanted to store items, but no nearby chest or barrel was found"));
        assertEquals("container_state_invalid", InventoryTaskController.inventoryOutcomeKind("store_in_container", false, "Stale container state blocked storage"));
        assertEquals("container_rejected_items", InventoryTaskController.inventoryOutcomeKind("store_in_container", false, "Nearby container rejected carried items"));
        assertEquals("container_retrieval_completed", InventoryTaskController.inventoryOutcomeKind("retrieve_from_container", true, "Retrieved items from container"));
        assertEquals("container_not_found", InventoryTaskController.inventoryOutcomeKind("retrieve_from_container", false, "Wanted to retrieve items, but no nearby chest or barrel was found"));
        assertEquals("container_state_invalid", InventoryTaskController.inventoryOutcomeKind("retrieve_from_container", false, "Stale container state blocked retrieval"));
        assertEquals("container_no_matching_items", InventoryTaskController.inventoryOutcomeKind("retrieve_from_container", false, "No matching items retrieved from nearby container"));
    }
}
