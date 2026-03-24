package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmEmergencyHandler {
    enum EmergencyLevel { NONE, LOW, MEDIUM, HIGH }

    static final String MOB_TRAMPLING = "mob_trampling";
    static final String WATER_OVERFLOW = "water_overflow";
    static final String FENCE_DAMAGE = "fence_damage";

    EmergencyLevel detectEmergency(String eventType) {
        if (eventType == null || eventType.isBlank()) {
            return EmergencyLevel.NONE;
        }
        return switch (eventType.toLowerCase(Locale.ROOT)) {
            case MOB_TRAMPLING -> EmergencyLevel.HIGH;
            case WATER_OVERFLOW -> EmergencyLevel.MEDIUM;
            case FENCE_DAMAGE -> EmergencyLevel.LOW;
            default -> EmergencyLevel.NONE;
        };
    }

    String emitEmergencyCode(String eventType, EmergencyLevel level) {
        return "farming:emergency:type="
            + normalize(eventType)
            + ":level="
            + (level == null ? EmergencyLevel.NONE : level).name().toLowerCase(Locale.ROOT);
    }

    boolean shouldStopFarming(EmergencyLevel level) {
        return level == EmergencyLevel.HIGH;
    }

    private String normalize(String eventType) {
        return eventType == null || eventType.isBlank() ? "unknown" : eventType.toLowerCase(Locale.ROOT);
    }
}
