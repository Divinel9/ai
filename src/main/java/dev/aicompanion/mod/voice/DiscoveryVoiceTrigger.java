package dev.aicompanion.mod.voice;

public final class DiscoveryVoiceTrigger {
    static final String STATUS_DISCOVERY_RARE = "voice:discovery:rare_item";
    static final String STATUS_CELEBRATION_GOAL = "voice:celebration:goal";

    public String onRareItemFound(String itemName) {
        return STATUS_DISCOVERY_RARE + ":item=" + (itemName == null || itemName.isBlank() ? "unknown" : itemName);
    }

    public String onGoalAchieved() {
        return STATUS_CELEBRATION_GOAL;
    }

    public boolean shouldTrigger(String discoveryType, boolean firstDiscovery) {
        return firstDiscovery || "rare_item".equals(discoveryType) || "goal".equals(discoveryType);
    }
}
