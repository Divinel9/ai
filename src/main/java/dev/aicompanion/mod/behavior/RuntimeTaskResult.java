package dev.aicompanion.mod.behavior;

public record RuntimeTaskResult(
    String taskId,
    String actionId,
    boolean success,
    String detail,
    String outcomeKind,
    long recordedAtTick
) {
    public RuntimeTaskResult(String taskId, String actionId, boolean success, String detail) {
        this(taskId, actionId, success, detail, success ? "completed" : "failed", -1L);
    }

    public RuntimeTaskResult {
        taskId = taskId == null ? "" : taskId;
        actionId = actionId == null ? "" : actionId;
        detail = detail == null ? "" : detail;
        outcomeKind = outcomeKind == null || outcomeKind.isBlank() ? (success ? "completed" : "failed") : outcomeKind;
    }

    public boolean matches(String otherTaskId, String otherActionId) {
        return this.taskId.equals(otherTaskId == null ? "" : otherTaskId)
            && this.actionId.equals(otherActionId == null ? "" : otherActionId);
    }

    public String actionFamily() {
        return switch (this.actionId) {
            case "EXPLORE_AREA", "LEAD_WAY" -> "exploration";
            case "GATHER_RESOURCE" -> "gathering";
            case "BUILD_STRUCTURE" -> "building";
            case "DIG_TERRAIN" -> "mining";
            case "COMBAT_SUPPORT" -> "combat";
            case "CRAFT_RECIPE", "SMELT_ITEMS" -> "crafting";
            case "PREPARE_FARMLAND", "PLANT_CROPS", "HARVEST_RIPE_CROPS" -> "farming";
            case "FEED_ANIMALS", "BREED_ANIMALS", "SHEAR_SHEEP", "MILK_COW" -> "animals";
            case "OPEN_VILLAGER_TRADE" -> "trade";
            case "TOGGLE_BLOCK", "RING_BELL", "PLAY_JUKEBOX" -> "utility";
            case "DELIVER_ITEMS_TO_PLAYER", "TAKE_ITEMS_FROM_PLAYER", "STORE_ITEMS_IN_CONTAINER", "RETRIEVE_ITEMS_FROM_CONTAINER",
                "EQUIP_ITEM", "DROP_ITEMS", "SORT_INVENTORY" -> "inventory";
            default -> "general";
        };
    }

    public String actionLabel() {
        return switch (this.actionId) {
            case "EXPLORE_AREA" -> "explore area";
            case "LEAD_WAY" -> "lead way";
            case "GATHER_RESOURCE" -> "gather resource";
            case "BUILD_STRUCTURE" -> "build structure";
            case "DIG_TERRAIN" -> "dig terrain";
            case "COMBAT_SUPPORT" -> "combat support";
            case "CRAFT_RECIPE" -> "craft recipe";
            case "SMELT_ITEMS" -> "smelt items";
            case "PREPARE_FARMLAND" -> "prepare farmland";
            case "PLANT_CROPS" -> "plant crops";
            case "HARVEST_RIPE_CROPS" -> "harvest crops";
            case "FEED_ANIMALS" -> "feed animals";
            case "BREED_ANIMALS" -> "breed animals";
            case "SHEAR_SHEEP" -> "shear sheep";
            case "MILK_COW" -> "milk cow";
            case "OPEN_VILLAGER_TRADE" -> "check villager trades";
            case "TOGGLE_BLOCK" -> "toggle block";
            case "RING_BELL" -> "ring bell";
            case "PLAY_JUKEBOX" -> "play jukebox";
            case "DELIVER_ITEMS_TO_PLAYER" -> "deliver items";
            case "TAKE_ITEMS_FROM_PLAYER" -> "take items";
            case "STORE_ITEMS_IN_CONTAINER" -> "store items";
            case "RETRIEVE_ITEMS_FROM_CONTAINER" -> "retrieve items";
            case "EQUIP_ITEM" -> "equip item";
            case "DROP_ITEMS" -> "drop items";
            case "SORT_INVENTORY" -> "sort inventory";
            default -> this.actionId.toLowerCase();
        };
    }
}
