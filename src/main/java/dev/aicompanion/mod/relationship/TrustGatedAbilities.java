package dev.aicompanion.mod.relationship;

import java.util.ArrayList;
import java.util.List;

public final class TrustGatedAbilities {
    static final double ABILITY_SHARE_LOOT_TRUST = 30.0D;
    static final double ABILITY_AUTO_HEAL_TRUST = 50.0D;
    static final double ABILITY_SACRIFICE_TRUST = 90.0D;
    private static final String ABILITY_SHARE_LOOT = "ability.share_loot";
    private static final String ABILITY_AUTO_HEAL = "ability.auto_heal";
    private static final String ABILITY_SACRIFICE = "ability.sacrifice";

    public boolean isAbilityUnlocked(String abilityCode, double trustLevel) {
        return switch (abilityCode == null ? "" : abilityCode) {
            case ABILITY_SHARE_LOOT -> trustLevel >= ABILITY_SHARE_LOOT_TRUST;
            case ABILITY_AUTO_HEAL -> trustLevel >= ABILITY_AUTO_HEAL_TRUST;
            case ABILITY_SACRIFICE -> trustLevel >= ABILITY_SACRIFICE_TRUST;
            default -> false;
        };
    }

    public List<String> getUnlockedAbilities(double trustLevel) {
        List<String> abilities = new ArrayList<>();
        if (trustLevel >= ABILITY_SHARE_LOOT_TRUST) {
            abilities.add(ABILITY_SHARE_LOOT);
        }
        if (trustLevel >= ABILITY_AUTO_HEAL_TRUST) {
            abilities.add(ABILITY_AUTO_HEAL);
        }
        if (trustLevel >= ABILITY_SACRIFICE_TRUST) {
            abilities.add(ABILITY_SACRIFICE);
        }
        return List.copyOf(abilities);
    }
}
