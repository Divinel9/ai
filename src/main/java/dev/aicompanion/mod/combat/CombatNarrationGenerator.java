package dev.aicompanion.mod.combat;

public final class CombatNarrationGenerator {
    static final String NARRATION_ENGAGE = "narration.engage";
    static final String NARRATION_DODGE = "narration.dodge";
    static final String NARRATION_BLOCK = "narration.block";
    static final String NARRATION_RETREAT = "narration.retreat";

    public String generateNarration(String actionType, String targetName) {
        String action = actionType == null ? "engage" : actionType;
        String target = targetName == null || targetName.isBlank() ? "unknown" : targetName;
        return switch (action) {
            case "dodge" -> NARRATION_DODGE + ":" + target;
            case "block" -> NARRATION_BLOCK + ":" + target;
            case "retreat" -> NARRATION_RETREAT + ":" + target;
            default -> NARRATION_ENGAGE + ":" + target;
        };
    }
}
