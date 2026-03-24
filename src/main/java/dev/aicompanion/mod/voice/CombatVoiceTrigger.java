package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.personality.PersonalityType;

public final class CombatVoiceTrigger {
    static final String STATUS_COMBAT_START = "voice:combat:start";
    static final String STATUS_COMBAT_VICTORY = "voice:combat:victory";
    static final String STATUS_COMBAT_RETREAT = "voice:combat:retreat";
    static final String STATUS_ALERT_CREEPER = "voice:alert:creeper";

    public String onCombatStart() {
        return STATUS_COMBAT_START;
    }

    public String onCombatStart(PersonalityType personality) {
        return switch (personality == null ? PersonalityType.CURIOUS : personality) {
            case BRAVE -> "combat:voice=battle_cry";
            case CAUTIOUS -> "combat:voice=cautious_engage";
            case LOYAL -> "combat:voice=protective_engage";
            case CURIOUS -> "combat:voice=observant_engage";
        };
    }

    public String onCombatVictory() {
        return STATUS_COMBAT_VICTORY;
    }

    public String onCombatVictory(PersonalityType personality) {
        return switch (personality == null ? PersonalityType.CURIOUS : personality) {
            case BRAVE -> "combat:voice=victory_shout";
            case LOYAL -> "combat:voice=protect_success";
            case CAUTIOUS -> "combat:voice=secure_area";
            case CURIOUS -> "combat:voice=target_cleared";
        };
    }

    public String onCombatRetreat() {
        return STATUS_COMBAT_RETREAT;
    }

    public String onCombatRetreat(PersonalityType personality) {
        return switch (personality == null ? PersonalityType.CURIOUS : personality) {
            case BRAVE -> "combat:voice=reluctant_retreat";
            case CAUTIOUS -> "combat:voice=wise_retreat";
            case LOYAL -> "combat:voice=player_first_retreat";
            case CURIOUS -> "combat:voice=regroup_and_watch";
        };
    }

    public String onCreeperDetected() {
        return STATUS_ALERT_CREEPER;
    }
}
