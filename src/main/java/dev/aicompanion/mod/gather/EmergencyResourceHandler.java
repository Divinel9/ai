package dev.aicompanion.mod.gather;

import java.util.Locale;

final class EmergencyResourceHandler {
    static final String CRISIS_NO_FOOD = "crisis.no_food";
    static final String CRISIS_NO_TOOL = "crisis.no_tool";
    static final String CRISIS_CODE = "resource.emergency";

    String handleResourceCrisis(String crisisType) {
        String normalized = crisisType == null ? "" : crisisType.trim().toLowerCase(Locale.ROOT);
        String action = switch (normalized) {
            case CRISIS_NO_FOOD -> "gather_food";
            case CRISIS_NO_TOOL -> "craft_wooden_pickaxe";
            default -> "stabilize";
        };
        return CRISIS_CODE + ":type=" + normalized + ":action=" + action;
    }
}
