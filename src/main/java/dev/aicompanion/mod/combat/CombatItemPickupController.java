package dev.aicompanion.mod.combat;

public final class CombatItemPickupController {
    public PickupPlan plan(boolean nearbyItems, int nearbyHostiles, boolean lowHealth, boolean lootPending) {
        if (!nearbyItems || !lootPending) {
            return new PickupPlan(false, "combat:item_pickup:idle");
        }
        if (lowHealth || nearbyHostiles > 0) {
            return new PickupPlan(false, "combat:item_pickup:defer");
        }
        return new PickupPlan(true, "combat:item_pickup:collect");
    }

    public record PickupPlan(boolean shouldCollect, String summaryCode) {
    }
}
