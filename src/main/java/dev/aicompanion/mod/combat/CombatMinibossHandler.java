package dev.aicompanion.mod.combat;

import java.util.Locale;

public final class CombatMinibossHandler {
    public MinibossPlan plan(String mobType, boolean summonAdds, boolean spellCharge, boolean mounted) {
        String normalized = mobType == null ? "unknown" : mobType.toLowerCase(Locale.ROOT);
        String strategy = normalized.contains("evoker") ? "interrupt_spell" : normalized.contains("ravager") ? "side_step_charge" : mounted ? "disrupt_mount" : "focus";
        int threat = (summonAdds ? 2 : 0) + (spellCharge ? 2 : 0) + (mounted ? 1 : 0);
        return new MinibossPlan(strategy, threat);
    }

    public record MinibossPlan(String strategy, int threat) {
    }
}
